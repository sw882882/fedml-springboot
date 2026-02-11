"""
Main entry point for the FedML client.

Usage:
    python -m fedml_client.main [options]
    
Environment variables:
    FEDML_SERVER_URL: Server URL (default: http://localhost:8080)
    FEDML_CLIENT_NAME: Client name (default: client-01)
    FEDML_LOCAL_EPOCHS: Number of local training epochs (default: 1)
    FEDML_BATCH_SIZE: Training batch size (default: 32)
    FEDML_LEARNING_RATE: Learning rate (default: 0.01)
"""

import argparse
import logging
import sys

from .client import FedMLClient
from .config import ClientConfig


def setup_logging(log_level: str = "INFO"):
    """Setup logging configuration."""
    logging.basicConfig(
        level=getattr(logging, log_level.upper()),
        format='%(asctime)s - %(name)s - %(levelname)s - %(message)s',
        handlers=[
            logging.StreamHandler(sys.stdout),
            logging.FileHandler('fedml_client.log')
        ]
    )


def main():
    """Main entry point."""
    parser = argparse.ArgumentParser(description='FedML Client')
    parser.add_argument('--server-url', type=str, default='http://localhost:8080',
                       help='Server URL')
    parser.add_argument('--client-name', type=str, default='client-01',
                       help='Client name')
    parser.add_argument('--epochs', type=int, default=1,
                       help='Number of local training epochs')
    parser.add_argument('--batch-size', type=int, default=32,
                       help='Training batch size')
    parser.add_argument('--learning-rate', type=float, default=0.01,
                       help='Learning rate')
    parser.add_argument('--max-rounds', type=int, default=None,
                       help='Maximum number of rounds to participate in')
    parser.add_argument('--log-level', type=str, default='INFO',
                       choices=['DEBUG', 'INFO', 'WARNING', 'ERROR'],
                       help='Logging level')
    parser.add_argument('--use-femnist', action='store_true',
                       help='Use FEMNIST dataset instead of dummy data')
    
    args = parser.parse_args()
    
    # Setup logging
    setup_logging(args.log_level)
    logger = logging.getLogger(__name__)
    
    # Create configuration
    config = ClientConfig(
        server_url=args.server_url,
        client_name=args.client_name,
        local_epochs=args.epochs,
        batch_size=args.batch_size,
        learning_rate=args.learning_rate
    )
    
    logger.info("=" * 80)
    logger.info("FedML Client Starting")
    logger.info("=" * 80)
    logger.info(f"Server URL: {config.server_url}")
    logger.info(f"Client Name: {config.client_name}")
    logger.info(f"Local Epochs: {config.local_epochs}")
    logger.info(f"Batch Size: {config.batch_size}")
    logger.info(f"Learning Rate: {config.learning_rate}")
    logger.info(f"Dataset: {'FEMNIST' if args.use_femnist else 'Dummy'}")
    logger.info(f"Max Rounds: {args.max_rounds if args.max_rounds else 'Unlimited'}")
    logger.info("=" * 80)
    
    # Create and run client
    client = FedMLClient(config, use_femnist=args.use_femnist)
    client.run(max_rounds=args.max_rounds)


if __name__ == '__main__':
    main()
