"""
Training utilities for local model training.

Supports both regression and classification tasks.
"""

import logging
import torch
import torch.nn as nn
import torch.optim as optim
from torch.utils.data import DataLoader, TensorDataset
from typing import Tuple, Optional

from .config import ClientConfig


logger = logging.getLogger(__name__)


class Trainer:
    """Handles local model training."""
    
    def __init__(self, config: ClientConfig, task_type: str = "classification"):
        """
        Initialize trainer.
        
        Args:
            config: Client configuration
            task_type: Type of task ('classification' or 'regression')
        """
        self.config = config
        self.task_type = task_type
        self.device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
        logger.info(f"Using device: {self.device}")
        logger.info(f"Task type: {task_type}")
        
        # Choose loss function based on task type
        if task_type == "classification":
            self.criterion = nn.CrossEntropyLoss()
        else:
            self.criterion = nn.MSELoss()
    
    def train(self, model: nn.Module, train_data: DataLoader) -> Tuple[nn.Module, int]:
        """
        Train the model locally for the configured number of epochs.
        
        Args:
            model: PyTorch model to train
            train_data: DataLoader with training data
            
        Returns:
            Tuple of (trained_model, num_samples)
        """
        model = model.to(self.device)
        model.train()
        
        optimizer = optim.SGD(model.parameters(), lr=self.config.learning_rate)
        
        num_samples = 0
        total_loss = 0.0
        
        for epoch in range(self.config.local_epochs):
            epoch_loss = 0.0
            batch_count = 0
            
            for batch_idx, batch_data in enumerate(train_data):
                if isinstance(batch_data, (tuple, list)) and len(batch_data) == 2:
                    data, target = batch_data
                else:
                    # Handle case where batch is just tensors
                    data = batch_data
                    target = batch_data
                
                data, target = data.to(self.device), target.to(self.device)
                
                optimizer.zero_grad()
                output = model(data)
                loss = self.criterion(output, target)
                loss.backward()
                optimizer.step()
                
                epoch_loss += loss.item()
                batch_count += 1
                num_samples += len(data)
            
            avg_loss = epoch_loss / batch_count if batch_count > 0 else 0
            total_loss += avg_loss
            logger.info(f"Epoch [{epoch + 1}/{self.config.local_epochs}], Loss: {avg_loss:.4f}")
        
        # Return total samples trained (across all epochs)
        total_samples = num_samples // self.config.local_epochs if self.config.local_epochs > 0 else 0
        logger.info(f"Training completed. Total samples: {total_samples}")
        
        return model, total_samples


def create_dummy_dataset(num_samples: int = 100, input_dim: int = 5, 
                        output_dim: int = 5, batch_size: int = 32) -> DataLoader:
    """
    Create a dummy dataset for testing (regression task).
    
    Args:
        num_samples: Number of samples to generate
        input_dim: Input dimension
        output_dim: Output dimension
        batch_size: Batch size for DataLoader
        
    Returns:
        DataLoader instance
    """
    # Generate random data
    X = torch.randn(num_samples, input_dim)
    y = torch.randn(num_samples, output_dim)
    
    dataset = TensorDataset(X, y)
    dataloader = DataLoader(dataset, batch_size=batch_size, shuffle=True)
    
    logger.info(f"Created dummy dataset with {num_samples} samples")
    return dataloader

