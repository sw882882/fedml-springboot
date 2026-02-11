"""
HTTP client for communicating with FedML server.
"""

import logging
import requests
import time
from typing import Dict, Optional, Tuple
from pathlib import Path

from .config import ClientConfig


logger = logging.getLogger(__name__)


class FedMLAPIClient:
    """Client for FedML server REST API."""
    
    def __init__(self, config: ClientConfig):
        self.config = config
        self.base_url = f"{config.server_url}{config.api_base_path}"
        self.session = requests.Session()
        
    def register_client(self, name: str) -> str:
        """
        Register a new client with the server.
        
        Args:
            name: Client name
            
        Returns:
            Client ID (UUID string)
        """
        url = f"{self.base_url}/clients/register"
        payload = {"name": name}
        
        logger.info(f"Registering client: {name}")
        response = self._post_with_retry(url, json=payload)
        
        client_id = response.json()["clientId"]
        logger.info(f"Client registered successfully. ID: {client_id}")
        return client_id
    
    def get_current_round(self) -> Dict:
        """
        Get information about the current round.
        
        Returns:
            Dictionary with round information including:
            - roundId: Current round number
            - status: Round status (OPEN, AGGREGATING, PUBLISHED)
            - minClients: Minimum clients required
            - globalModel: Global model information with downloadUrl and hash
            - updatesReceived: Number of updates received so far
        """
        url = f"{self.base_url}/rounds/current"
        response = self._get_with_retry(url)
        return response.json()
    
    def download_global_model(self, round_id: int, save_path: Path) -> Tuple[bytes, str]:
        """
        Download the global model for a specific round.
        
        Args:
            round_id: Round ID
            save_path: Path to save the model file
            
        Returns:
            Tuple of (model_bytes, model_hash)
        """
        url = f"{self.base_url}/models/global?roundId={round_id}"
        
        logger.info(f"Downloading global model for round {round_id}")
        response = self._get_with_retry(url)
        
        model_bytes = response.content
        
        # Save to disk
        save_path.parent.mkdir(parents=True, exist_ok=True)
        with open(save_path, 'wb') as f:
            f.write(model_bytes)
        
        logger.info(f"Global model downloaded and saved to {save_path}")
        return model_bytes, None
    
    def submit_update(self, round_id: int, client_id: str, num_samples: int,
                     base_model_hash: str, delta_path: Path) -> Dict:
        """
        Submit a delta update to the server.
        
        Args:
            round_id: Round ID
            client_id: Client ID (UUID)
            num_samples: Number of training samples used
            base_model_hash: Hash of the base global model
            delta_path: Path to the delta .npz file
            
        Returns:
            Response dictionary with 'accepted' and 'updateId'
        """
        url = f"{self.base_url}/rounds/{round_id}/updates"
        
        data = {
            'clientId': client_id,
            'numSamples': str(num_samples),
            'baseModelHash': base_model_hash
        }
        
        with open(delta_path, 'rb') as f:
            files = {'delta': ('delta.npz', f, 'application/octet-stream')}
            
            logger.info(f"Submitting update for round {round_id}")
            response = self._post_with_retry(url, data=data, files=files)
        
        result = response.json()
        if result.get('accepted'):
            logger.info(f"Update accepted. Update ID: {result.get('updateId')}")
        else:
            logger.warning(f"Update not accepted")
        
        return result
    
    def get_round_status(self, round_id: int) -> Dict:
        """
        Get detailed status of a specific round.
        
        Args:
            round_id: Round ID
            
        Returns:
            Dictionary with round status information
        """
        url = f"{self.base_url}/rounds/{round_id}"
        response = self._get_with_retry(url)
        return response.json()
    
    def _get_with_retry(self, url: str, **kwargs) -> requests.Response:
        """Make GET request with exponential backoff retry."""
        return self._request_with_retry('GET', url, **kwargs)
    
    def _post_with_retry(self, url: str, **kwargs) -> requests.Response:
        """Make POST request with exponential backoff retry."""
        return self._request_with_retry('POST', url, **kwargs)
    
    def _request_with_retry(self, method: str, url: str, **kwargs) -> requests.Response:
        """
        Make HTTP request with exponential backoff retry on failure.
        
        Args:
            method: HTTP method (GET, POST, etc.)
            url: Request URL
            **kwargs: Additional arguments for requests
            
        Returns:
            Response object
            
        Raises:
            requests.RequestException: If all retries fail
        """
        last_exception = None
        
        for attempt in range(self.config.max_retries):
            try:
                response = self.session.request(method, url, **kwargs)
                response.raise_for_status()
                return response
                
            except requests.RequestException as e:
                last_exception = e
                
                # Special handling for certain status codes
                if hasattr(e, 'response') and e.response is not None:
                    status_code = e.response.status_code
                    
                    # Don't retry client errors (4xx) except timeout-related
                    if 400 <= status_code < 500 and status_code not in [408, 429]:
                        logger.error(f"Client error {status_code}: {e}")
                        raise
                
                # Exponential backoff
                if attempt < self.config.max_retries - 1:
                    delay = self.config.retry_delay_seconds * (2 ** attempt)
                    logger.warning(f"Request failed (attempt {attempt + 1}/{self.config.max_retries}). "
                                 f"Retrying in {delay}s... Error: {e}")
                    time.sleep(delay)
        
        # All retries exhausted
        logger.error(f"Request failed after {self.config.max_retries} attempts")
        raise last_exception
