"""
Dataset loading utilities for federated learning.

Supports FEMNIST and other datasets with proper federated data partitioning.
"""

import logging
import torch
import numpy as np
from pathlib import Path
from typing import Tuple, Optional, List
from torch.utils.data import DataLoader, TensorDataset, Subset
import torchvision.transforms as transforms
from torchvision.datasets import MNIST, EMNIST

from .config import ClientConfig


logger = logging.getLogger(__name__)


class FEMNISTDataLoader:
    """
    Loads FEMNIST (Federated Extended MNIST) or MNIST data locally.
    
    FEMNIST contains handwritten characters from 62 classes (0-9, a-z, A-Z)
    Each client gets a subset of the data (simulating federated setup)
    """
    
    def __init__(self, config: ClientConfig, client_id: str):
        """
        Initialize FEMNIST data loader.
        
        Args:
            config: ClientConfig with dataset parameters
            client_id: Unique client identifier for data partitioning
        """
        self.config = config
        self.client_id = client_id
        self.data_dir = Path(config.data_dir)
        self.data_dir.mkdir(parents=True, exist_ok=True)
        
        # Set random seed for reproducible client-specific partitioning
        self.seed = self._seed_from_client_id(client_id)
        
        logger.info(f"Initialized FEMNIST loader for client {client_id} with seed {self.seed}")
    
    @staticmethod
    def _seed_from_client_id(client_id: str) -> int:
        """Convert client ID to reproducible seed."""
        return sum(ord(c) for c in client_id.split('-')[0]) % 10000
    
    def load(self, use_test_data: bool = False) -> DataLoader:
        """
        Load client's portion of FEMNIST data.
        
        Args:
            use_test_data: If True, load test set; otherwise load training set
            
        Returns:
            DataLoader with client's data
        """
        logger.info("Downloading and loading FEMNIST dataset...")
        
        # Download EMNIST (Extended MNIST) which includes letters
        # We'll use 'balanced' split that includes digits 0-9 (10 classes)
        # and letters A-Z, a-z (52 classes) = 62 total, but we can focus on digits
        transform = transforms.Compose([
            transforms.ToTensor(),
            transforms.Normalize((0.1307,), (0.3081,))
        ])
        
        # For now, use MNIST (10 classes) for simplicity; can upgrade to full EMNIST
        dataset = MNIST(
            root=str(self.data_dir),
            train=not use_test_data,
            download=True,
            transform=transform
        )
        
        # Partition data for this client
        client_subset = self._partition_data_for_client(dataset)
        
        logger.info(f"Loaded {len(client_subset)} samples for client")
        
        dataloader = DataLoader(
            client_subset,
            batch_size=self.config.batch_size,
            shuffle=True,
            num_workers=0  # Set to 0 to avoid multiprocessing issues
        )
        
        return dataloader
    
    def _partition_data_for_client(self, dataset) -> Subset:
        """
        Partition dataset so each client gets different samples.
        
        Simple approach: Each client gets a deterministic subset based on their ID.
        In production, use more sophisticated partitioning strategies.
        
        Args:
            dataset: PyTorch dataset
            
        Returns:
            Subset of dataset for this client
        """
        num_samples = len(dataset)
        rng = np.random.RandomState(self.seed)
        
        # Shuffle indices deterministically based on client ID
        indices = rng.permutation(num_samples)
        
        # Each client gets (1 / num_clients_estimate) of data
        # Assuming ~10 clients for simplicity
        num_clients_estimate = 10
        samples_per_client = num_samples // num_clients_estimate
        
        start_idx = (self.seed % num_clients_estimate) * samples_per_client
        end_idx = start_idx + samples_per_client
        
        # Ensure we don't go out of bounds on the last client
        end_idx = min(end_idx, num_samples)
        
        client_indices = indices[start_idx:end_idx].tolist()
        
        logger.info(f"Client partition: indices {start_idx}-{end_idx} (total {len(client_indices)} samples)")
        
        return Subset(dataset, client_indices)


class EMNISTDataLoader:
    """
    Loads EMNIST (Extended MNIST) data with 62 classes.
    
    EMNIST includes:
    - Digits: 0-9 (10 classes)
    - Lowercase letters: a-z (26 classes)
    - Uppercase letters: A-Z (26 classes)
    """
    
    def __init__(self, config: ClientConfig, client_id: str):
        """
        Initialize EMNIST data loader.
        
        Args:
            config: ClientConfig with dataset parameters
            client_id: Unique client identifier for data partitioning
        """
        self.config = config
        self.client_id = client_id
        self.data_dir = Path(config.data_dir)
        self.data_dir.mkdir(parents=True, exist_ok=True)
        
        # Set random seed for reproducible client-specific partitioning
        self.seed = self._seed_from_client_id(client_id)
        
        logger.info(f"Initialized EMNIST loader for client {client_id} with seed {self.seed}")
    
    @staticmethod
    def _seed_from_client_id(client_id: str) -> int:
        """Convert client ID to reproducible seed."""
        return sum(ord(c) for c in client_id.split('-')[0]) % 10000
    
    def load(self, use_test_data: bool = False, split: str = 'balanced') -> DataLoader:
        """
        Load client's portion of EMNIST data.
        
        Args:
            use_test_data: If True, load test set; otherwise load training set
            split: EMNIST split type ('balanced', 'byclass', 'bymerge', 'digits', 'letters', 'mnist')
            
        Returns:
            DataLoader with client's data
        """
        logger.info(f"Downloading and loading EMNIST dataset ({split})...")
        
        transform = transforms.Compose([
            transforms.ToTensor(),
            transforms.Normalize((0.1307,), (0.3081,))
        ])
        
        # EMNIST 'balanced' has 47 classes
        # EMNIST 'digits' has 10 classes (just 0-9)
        # EMNIST 'letters' has 26 classes (a-z)
        dataset = EMNIST(
            root=str(self.data_dir),
            train=not use_test_data,
            split=split,  # Use specified split
            download=True,
            transform=transform
        )
        
        # Partition data for this client
        client_subset = self._partition_data_for_client(dataset)
        
        logger.info(f"Loaded {len(client_subset)} samples for client")
        
        dataloader = DataLoader(
            client_subset,
            batch_size=self.config.batch_size,
            shuffle=True,
            num_workers=0
        )
        
        return dataloader
    
    def _partition_data_for_client(self, dataset) -> Subset:
        """
        Partition dataset so each client gets different samples.
        
        Args:
            dataset: PyTorch dataset
            
        Returns:
            Subset of dataset for this client
        """
        num_samples = len(dataset)
        rng = np.random.RandomState(self.seed)
        
        # Shuffle indices deterministically based on client ID
        indices = rng.permutation(num_samples)
        
        # Each client gets a different slice
        num_clients_estimate = 10
        samples_per_client = num_samples // num_clients_estimate
        
        start_idx = (self.seed % num_clients_estimate) * samples_per_client
        end_idx = start_idx + samples_per_client
        end_idx = min(end_idx, num_samples)
        
        client_indices = indices[start_idx:end_idx].tolist()
        
        logger.info(f"Client partition: indices {start_idx}-{end_idx} (total {len(client_indices)} samples)")
        
        return Subset(dataset, client_indices)


def get_femnist_loaders(config: ClientConfig, client_id: str) -> Tuple[DataLoader, DataLoader]:
    """
    Get both train and test loaders for FEMNIST.
    
    Args:
        config: ClientConfig
        client_id: Client identifier
        
    Returns:
        Tuple of (train_loader, test_loader)
    """
    loader = FEMNISTDataLoader(config, client_id)
    train_loader = loader.load(use_test_data=False)
    test_loader = loader.load(use_test_data=True)
    return train_loader, test_loader


def get_emnist_loaders(config: ClientConfig, client_id: str, 
                       split: str = 'digits') -> Tuple[DataLoader, DataLoader]:
    """
    Get both train and test loaders for EMNIST.
    
    Args:
        config: ClientConfig
        client_id: Client identifier
        split: EMNIST split type
        
    Returns:
        Tuple of (train_loader, test_loader)
    """
    loader = EMNISTDataLoader(config, client_id)
    train_loader = loader.load(use_test_data=False, split=split)
    test_loader = loader.load(use_test_data=True, split=split)
    return train_loader, test_loader
