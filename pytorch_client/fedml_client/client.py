"""
Main FedML client implementation.

Coordinates the federated learning workflow:
1. Register with server (or load saved client ID)
2. Poll for current round
3. Download global model
4. Train locally
5. Compute and submit delta
6. Wait for next round
"""

import json
import logging
import time
from pathlib import Path
from typing import Optional

from .api_client import FedMLAPIClient
from .config import ClientConfig
from .model import create_model
from .serialization import compute_delta, compute_hash, npz_to_model, model_to_npz
from .trainer import Trainer, create_dummy_dataset
from .data_loader import FEMNISTDataLoader


logger = logging.getLogger(__name__)


class FedMLClient:
    """Main federated learning client."""
    
    def __init__(self, config: ClientConfig, use_femnist: bool = True):
        """
        Initialize FedML client.
        
        Args:
            config: Client configuration
            use_femnist: If True, use FEMNIST dataset; else use dummy data
        """
        self.config = config
        self.use_femnist = use_femnist
        
        if self.config.client_state_file == "./client_state.json":
            self.config.client_state_file = (
                f"./client_state_{self.config.client_name}.json")
        
        self.api_client = FedMLAPIClient(config)
        
        # Use appropriate task type based on dataset
        task_type = "classification" if use_femnist else "regression"
        self.trainer = Trainer(config, task_type=task_type)
        
        # Client state
        self.client_id: Optional[str] = None
        self.current_round_id: Optional[int] = None
        
        # Directories
        self.model_dir = Path(config.model_dir)
        self.model_dir.mkdir(parents=True, exist_ok=True)
        
        self.data_dir = Path(config.data_dir)
        self.data_dir.mkdir(parents=True, exist_ok=True)
        
        logger.info(f"Initialized client with use_femnist={use_femnist}")
    
    def run(self, max_rounds: Optional[int] = None):
        """
        Run the federated learning client loop.
        
        Args:
            max_rounds: Maximum number of rounds to participate in (None = unlimited)
        """
        logger.info("Starting FedML client...")
        
        # Load or register client
        self._load_or_register_client()
        
        rounds_completed = 0
        
        try:
            while max_rounds is None or rounds_completed < max_rounds:
                try:
                    # Execute one round
                    self._execute_round()
                    rounds_completed += 1
                    
                    logger.info(f"Completed round. Total rounds: {rounds_completed}")
                    
                    # Wait before polling for next round
                    logger.info(f"Waiting {self.config.poll_interval_seconds}s before checking for next round...")
                    time.sleep(self.config.poll_interval_seconds)
                    
                except Exception as e:
                    logger.error(f"Error in round execution: {e}", exc_info=True)
                    logger.info(f"Retrying in {self.config.poll_interval_seconds}s...")
                    time.sleep(self.config.poll_interval_seconds)
        
        except KeyboardInterrupt:
            logger.info("Client interrupted by user")
        
        finally:
            logger.info(f"FedML client stopped. Total rounds completed: {rounds_completed}")
    
    def _execute_round(self):
        """Execute one complete round of federated learning."""
        
        # 1. Get current round info
        logger.info("Fetching current round information...")
        round_info = self.api_client.get_current_round()
        
        round_id = round_info['roundId']
        round_status = round_info['status']
        
        logger.info(f"Current round: {round_id}, Status: {round_status}")
        
        # Skip if we've already participated in this round
        if self.current_round_id == round_id:
            logger.info(f"Already participated in round {round_id}. Waiting for next round...")
            return
        
        # Wait if round is not open
        if round_status != 'OPEN':
            logger.info(f"Round {round_id} is not open. Waiting...")
            return
        
        # 2. Download global model
        global_model_info = round_info.get('globalModel')
        if not global_model_info:
            logger.warning("No global model available yet. Waiting...")
            return
        
        global_model_hash = global_model_info['hash']
        global_model_path = self.model_dir / f"global_model_round_{round_id}.npz"
        
        self.api_client.download_global_model(round_id, global_model_path)
        
        # 3. Load global model into PyTorch
        logger.info("Loading global model into PyTorch...")
        model = create_model(model_type="cnn" if self.use_femnist else "simple")
        global_model = create_model(model_type="cnn" if self.use_femnist else "simple")
        
        npz_to_model(global_model_path, model)
        npz_to_model(global_model_path, global_model)
        
        # 4. Train locally
        logger.info("Starting local training...")
        train_data = self._load_training_data()
        trained_model, num_samples = self.trainer.train(model, train_data)
        
        # 5. Compute delta
        logger.info("Computing delta...")
        delta_path = self.model_dir / f"delta_round_{round_id}.npz"
        compute_delta(global_model, trained_model, delta_path)
        
        # 6. Submit update
        logger.info("Submitting update to server...")
        try:
            result = self.api_client.submit_update(
                round_id=round_id,
                client_id=self.client_id,
                num_samples=num_samples,
                base_model_hash=global_model_hash,
                delta_path=delta_path
            )
            
            if result.get('accepted'):
                logger.info(f"Update accepted by server! Update ID: {result.get('updateId')}")
                self.current_round_id = round_id
                self._save_client_state()
            else:
                logger.warning("Update was not accepted by server")
        
        except Exception as e:
            logger.error(f"Failed to submit update: {e}")
            raise
    
    def _load_or_register_client(self):
        """Load saved client ID or register a new client."""
        state_file = Path(self.config.client_state_file)
        
        if state_file.exists():
            logger.info("Loading saved client state...")
            with open(state_file, 'r') as f:
                state = json.load(f)
                self.client_id = state.get('client_id')
                self.current_round_id = state.get('current_round_id')
                logger.info(f"Loaded client ID: {self.client_id}")
        
        if not self.client_id:
            logger.info("No saved client ID found. Registering new client...")
            self.client_id = self.api_client.register_client(self.config.client_name)
            self._save_client_state()
    
    def _save_client_state(self):
        """Save client state to disk."""
        state_file = Path(self.config.client_state_file)
        state_file.parent.mkdir(parents=True, exist_ok=True)
        
        state = {
            'client_id': self.client_id,
            'current_round_id': self.current_round_id
        }
        
        with open(state_file, 'w') as f:
            json.dump(state, f, indent=2)
        
        logger.debug(f"Saved client state to {state_file}")
    
    def _load_training_data(self):
        """
        Load training data for this client.
        
        Uses FEMNIST if enabled, otherwise uses dummy data.
        """
        logger.info("Loading training data...")
        
        if self.use_femnist:
            # Load FEMNIST data
            loader = FEMNISTDataLoader(self.config, self.client_id)
            return loader.load(use_test_data=False)
        else:
            # Use dummy data (for testing/compatibility)
            return create_dummy_dataset(
                num_samples=100,
                batch_size=self.config.batch_size
            )

