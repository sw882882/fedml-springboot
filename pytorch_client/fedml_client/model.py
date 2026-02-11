"""
PyTorch models for federated learning.

Includes CNN models suitable for MNIST/FEMNIST image classification.
"""

import torch
import torch.nn as nn
import torch.nn.functional as F


class SimpleCNN(nn.Module):
    """
    Simple CNN for MNIST/FEMNIST classification.
    
    Architecture:
    - Conv2d(1, 32, kernel=3, padding=1)
    - Conv2d(32, 64, kernel=3, padding=1)
    - FC(64*7*7, 128)
    - FC(128, num_classes)
    
    This matches MNIST image format (1-channel, 28x28)
    """
    
    def __init__(self, num_classes: int = 10):
        super().__init__()
        self.num_classes = num_classes
        
        # Convolutional layers
        self.conv1 = nn.Conv2d(1, 32, kernel_size=3, stride=1, padding=1)
        self.pool1 = nn.MaxPool2d(2, 2)  # 28x28 -> 14x14
        
        self.conv2 = nn.Conv2d(32, 64, kernel_size=3, stride=1, padding=1)
        self.pool2 = nn.MaxPool2d(2, 2)  # 14x14 -> 7x7
        
        # Fully connected layers
        self.fc1 = nn.Linear(64 * 7 * 7, 128)
        self.fc2 = nn.Linear(128, num_classes)
        
        self.dropout = nn.Dropout(0.5)
    
    def forward(self, x: torch.Tensor) -> torch.Tensor:
        """Forward pass."""
        # Conv layer 1
        x = F.relu(self.conv1(x))
        x = self.pool1(x)
        
        # Conv layer 2
        x = F.relu(self.conv2(x))
        x = self.pool2(x)
        
        # Flatten
        x = x.view(x.size(0), -1)
        
        # FC layers
        x = F.relu(self.fc1(x))
        x = self.dropout(x)
        x = self.fc2(x)
        
        return x


class SimpleModel(nn.Module):
    """
    A simple feedforward neural network for backward compatibility.
    
    This is kept for compatibility with existing seed models.
    Use SimpleCNN for new experiments.
    """
    
    def __init__(self, input_dim: int = 5, hidden_dim: int = 10, output_dim: int = 5):
        super().__init__()
        self.layer1 = nn.Linear(input_dim, hidden_dim)
        self.layer2 = nn.Linear(hidden_dim, output_dim)
    
    def forward(self, x: torch.Tensor) -> torch.Tensor:
        """Forward pass."""
        x = F.relu(self.layer1(x))
        x = self.layer2(x)
        return x


def create_model(model_type: str = "cnn", num_classes: int = 10) -> nn.Module:
    """
    Factory function to create a model instance.
    
    Args:
        model_type: Type of model ('cnn', 'simple')
        num_classes: Number of output classes
        
    Returns:
        PyTorch model instance
    """
    if model_type == "cnn":
        return SimpleCNN(num_classes=num_classes)
    elif model_type == "simple":
        return SimpleModel()
    else:
        raise ValueError(f"Unknown model type: {model_type}")

