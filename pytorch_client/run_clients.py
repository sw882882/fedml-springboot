#!/usr/bin/env python3
"""
Helper script to run multiple FedML clients simultaneously.

Usage:
    python run_clients.py --num-clients 3 --max-rounds 10
    python run_clients.py --num-clients 5 --use-femnist

This will start multiple clients that participate in federated learning.
"""

import argparse
import subprocess
import sys
import time
from pathlib import Path


def main():
    parser = argparse.ArgumentParser(description='Run multiple FedML clients')
    parser.add_argument('--num-clients', type=int, default=3,
                       help='Number of clients to run (default: 3)')
    parser.add_argument('--server-url', type=str, default='http://localhost:8080',
                       help='Server URL (default: http://localhost:8080)')
    parser.add_argument('--max-rounds', type=int, default=None,
                       help='Maximum rounds per client (default: unlimited)')
    parser.add_argument('--epochs', type=int, default=1,
                       help='Local epochs (default: 1)')
    parser.add_argument('--batch-size', type=int, default=32,
                       help='Batch size (default: 32)')
    parser.add_argument('--log-level', type=str, default='INFO',
                       choices=['DEBUG', 'INFO', 'WARNING', 'ERROR'],
                       help='Logging level (default: INFO)')
    parser.add_argument('--use-femnist', action='store_true',
                       help='Use FEMNIST dataset (default: dummy data)')
    parser.add_argument('--learning-rate', type=float, default=0.01,
                       help='Learning rate (default: 0.01)')
    
    args = parser.parse_args()
    
    print("=" * 80)
    print(f"Starting {args.num_clients} FedML clients")
    print("=" * 80)
    print(f"Server URL: {args.server_url}")
    print(f"Max rounds: {args.max_rounds if args.max_rounds else 'Unlimited'}")
    print(f"Dataset: {'FEMNIST' if args.use_femnist else 'Dummy'}")
    print(f"Local epochs: {args.epochs}")
    print(f"Batch size: {args.batch_size}")
    print(f"Learning rate: {args.learning_rate}")
    print("=" * 80)
    print()
    
    processes = []
    
    try:
        for i in range(args.num_clients):
            client_name = f"client-{i+1:02d}"
            
            cmd = [
                sys.executable, '-m', 'fedml_client.main',
                '--server-url', args.server_url,
                '--client-name', client_name,
                '--epochs', str(args.epochs),
                '--batch-size', str(args.batch_size),
                '--log-level', args.log_level,
                '--learning-rate', str(args.learning_rate)
            ]
            
            if args.max_rounds:
                cmd.extend(['--max-rounds', str(args.max_rounds)])
            
            if args.use_femnist:
                cmd.append('--use-femnist')
            
            print(f"Starting {client_name}...")
            
            # Create log file for this client
            log_file = open(f'{client_name}.log', 'w')
            
            process = subprocess.Popen(
                cmd,
                stdout=log_file,
                stderr=subprocess.STDOUT,
                bufsize=1
            )
            
            processes.append((client_name, process, log_file))
            time.sleep(1)  # Stagger client starts
        
        print()
        print(f"All {args.num_clients} clients started!")
        print()
        print("Logs are being written to:")
        for client_name, _, _ in processes:
            print(f"  - {client_name}.log")
        print()
        print("Press Ctrl+C to stop all clients")
        print()
        
        # Wait for all processes
        for client_name, process, _ in processes:
            process.wait()
            print(f"{client_name} finished")
    
    except KeyboardInterrupt:
        print("\n\nStopping all clients...")
        for client_name, process, log_file in processes:
            process.terminate()
            log_file.close()
        
        # Wait for processes to terminate
        for client_name, process, _ in processes:
            process.wait()
            print(f"{client_name} stopped")
    
    print("\nAll clients stopped")


if __name__ == '__main__':
    main()
