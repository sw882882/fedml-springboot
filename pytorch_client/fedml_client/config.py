"""
Configuration module for FedML client.
"""

import os
from dataclasses import dataclass
from typing import Optional


@dataclass
class ClientConfig:
    """Configuration for FedML client."""
    
    # Server connection
    server_url: str = "http://localhost:8080"
    api_base_path: str = "/api/v1"
    
    # Client identity
    client_name: str = "client-01"
    client_id: Optional[str] = None
    
    # Training parameters
    local_epochs: int = 1
    batch_size: int = 32
    learning_rate: float = 0.01
    
    # Polling and retry
    poll_interval_seconds: int = 5
    max_retries: int = 3
    retry_delay_seconds: int = 2
    
    # Storage
    data_dir: str = "./data"
    model_dir: str = "./models"
    client_state_file: str = "./client_state.json"
    
    @classmethod
    def from_env(cls) -> 'ClientConfig':
        """Create configuration from environment variables."""
        return cls(
            server_url=os.getenv("FEDML_SERVER_URL", "http://localhost:8080"),
            client_name=os.getenv("FEDML_CLIENT_NAME", "client-01"),
            local_epochs=int(os.getenv("FEDML_LOCAL_EPOCHS", "1")),
            batch_size=int(os.getenv("FEDML_BATCH_SIZE", "32")),
            learning_rate=float(os.getenv("FEDML_LEARNING_RATE", "0.01")),
            poll_interval_seconds=int(os.getenv("FEDML_POLL_INTERVAL", "5")),
        )
