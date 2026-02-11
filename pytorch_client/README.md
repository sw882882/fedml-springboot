# FedML Python Client

Python client for participating in federated learning with the FedML Spring Boot server.

## Installation

```bash
pip install -r requirements.txt
```

## Quick Start

```bash
python -m fedml_client.main --client-name client-01
```

## Usage

### Basic Usage

```bash
python -m fedml_client.main \
    --server-url http://localhost:8080 \
    --client-name client-01 \
    --epochs 1 \
    --batch-size 32 \
    --learning-rate 0.01
```

### Environment Variables

```bash
export FEDML_SERVER_URL=http://localhost:8080
export FEDML_CLIENT_NAME=client-01
export FEDML_LOCAL_EPOCHS=1
export FEDML_BATCH_SIZE=32
export FEDML_LEARNING_RATE=0.01

python -m fedml_client.main
```

### Command-Line Options

- `--server-url`: FedML server URL (default: http://localhost:8080)
- `--client-name`: Unique client name (default: client-01)
- `--epochs`: Number of local training epochs (default: 1)
- `--batch-size`: Training batch size (default: 32)
- `--learning-rate`: Learning rate (default: 0.01)
- `--max-rounds`: Maximum rounds to participate in (default: unlimited)
- `--log-level`: Logging level (DEBUG, INFO, WARNING, ERROR)

## Customization

### 1. Replace the Model

Edit `fedml_client/model.py`:

```python
import torch.nn as nn

class YourModel(nn.Module):
    def __init__(self):
        super().__init__()
        # Define your architecture
        self.layer1 = nn.Linear(784, 128)
        self.layer2 = nn.Linear(128, 10)

    def forward(self, x):
        x = torch.relu(self.layer1(x))
        x = self.layer2(x)
        return x

def create_model():
    return YourModel()
```

### 2. Load Your Dataset

Edit `fedml_client/client.py`, method `_load_training_data()`:

```python
def _load_training_data(self):
    # Load your dataset
    # Each client should have different data (simulating data heterogeneity)
    dataset = YourDataset(client_id=self.client_id)
    return DataLoader(dataset, batch_size=self.config.batch_size, shuffle=True)
```

### 3. Customize Training

Edit `fedml_client/trainer.py`:

```python
def train(self, model, train_data):
    model.train()

    # Change loss function
    criterion = nn.CrossEntropyLoss()  # or your custom loss

    # Change optimizer
    optimizer = optim.Adam(model.parameters(), lr=self.config.learning_rate)

    # Your training loop
    # ...
```

## Architecture

### Client Workflow

1. **Register**: Register with server (or load saved client ID)
2. **Poll**: Get current round information
3. **Download**: Download global model
4. **Train**: Train model locally on client's data
5. **Delta**: Compute delta = local_model - global_model
6. **Submit**: Upload delta to server
7. **Wait**: Poll for next round and repeat

### State Management

The client saves its state to `client_state.json`:

```json
{
  "client_id": "550e8400-e29b-41d4-a716-446655440000",
  "current_round_id": 5
}
```

This ensures the client doesn't re-register and tracks which rounds it has participated in.

### File Structure

```
pytorch_client/
├── fedml_client/
│   ├── __init__.py          # Package initialization
│   ├── main.py              # Entry point with argument parsing
│   ├── client.py            # Main client loop and coordination
│   ├── api_client.py        # HTTP communication with server
│   ├── config.py            # Configuration dataclass
│   ├── model.py             # PyTorch model definition
│   ├── trainer.py           # Local training logic
│   └── serialization.py     # NPZ serialization and delta computation
├── requirements.txt         # Python dependencies
└── README.md               # This file
```

## Advanced Usage

### Running Multiple Clients

Simulate multiple clients by running in separate terminals:

```bash
# Terminal 1
python -m fedml_client.main --client-name client-01

# Terminal 2
python -m fedml_client.main --client-name client-02

# Terminal 3
python -m fedml_client.main --client-name client-03
```

Each client will have its own state file and participate independently.

### Limited Round Participation

Run for only 10 rounds:

```bash
python -m fedml_client.main --client-name client-01 --max-rounds 10
```

### Debug Mode

Enable debug logging:

```bash
python -m fedml_client.main --client-name client-01 --log-level DEBUG
```

## Troubleshooting

### Client can't connect to server

```
ConnectionError: Unable to connect to server
```

**Solution**: Verify server is running:

```bash
curl http://localhost:8080/actuator/health
```

### Update rejected: 412 Precondition Failed

```
412 Precondition Failed: Base model hash mismatch
```

**Solution**: Client has stale model. It will automatically retry with fresh model on next iteration.

### Update rejected: 409 Conflict

```
409 Conflict: Update already submitted for this round
```

**Solution**: Client already participated in this round. Wait for next round.

### Import errors

```
ModuleNotFoundError: No module named 'torch'
```

**Solution**: Install dependencies:

```bash
pip install -r requirements.txt
```

## Dependencies

- `numpy>=1.24.0`: Array operations and NPZ serialization
- `torch>=2.0.0`: PyTorch for deep learning
- `requests>=2.31.0`: HTTP client for API communication

## Notes

### NPZ Format

Models are serialized as NPZ (NumPy ZIP) files:

- Compatible with Java server
- Maps parameter names to float32 arrays
- Example: `layer1.weight`, `layer1.bias`, etc.

### Delta Computation

Delta is computed as:

```python
delta[param] = local_model[param] - global_model[param]
```

All arrays are converted to float32 for consistency.

### Retry Logic

The client implements exponential backoff:

- Initial retry after 2 seconds
- Doubles on each retry (2s, 4s, 8s, ...)
- Maximum 3 retries by default

## Development

### Running Tests

```bash
pytest tests/
```

### Code Structure

- **api_client.py**: Low-level HTTP operations with retry logic
- **client.py**: High-level FL workflow coordination
- **serialization.py**: Model I/O and delta computation
- **trainer.py**: Local training implementation
- **model.py**: Model architecture (customize this!)

### Adding New Features

To add custom logging or metrics:

1. Import in `client.py`:

   ```python
   import your_metrics_library
   ```

2. Add to training loop:
   ```python
   def _execute_round(self):
       # ... existing code ...

       # Your custom logging
       metrics.log_round(round_id, num_samples)
   ```

## See Also

- [Project README](../README.md) for complete system documentation
- [specs.md](../specs.md) for detailed API specification
- Server documentation in `fed-server/` directory
