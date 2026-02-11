"""
Model serialization utilities for NPZ format.

Handles conversion between PyTorch state dicts and NPZ format for
compatibility with the Java server.
"""

import logging
import numpy as np
import torch
import torch.nn as nn
from pathlib import Path
from typing import Dict, OrderedDict


logger = logging.getLogger(__name__)


def model_to_npz(model: nn.Module, save_path: Path) -> Dict[str, np.ndarray]:
    """
    Convert PyTorch model to NPZ format.
    
    Args:
        model: PyTorch model
        save_path: Path to save the NPZ file
        
    Returns:
        Dictionary mapping parameter names to numpy arrays
    """
    state_dict = model.state_dict()
    
    # Convert tensors to numpy float32 arrays
    np_dict = {}
    for name, param in state_dict.items():
        # Flatten the parameter name (replace dots with underscores for compatibility)
        # Keep the structure: layer1.weight, layer1.bias, etc.
        np_dict[name] = param.cpu().detach().numpy().astype(np.float32)
    
    # Save to NPZ
    save_path.parent.mkdir(parents=True, exist_ok=True)
    np.savez(save_path, **np_dict)
    
    logger.debug(f"Saved model to NPZ: {save_path}")
    return np_dict


def npz_to_model(npz_path: Path, model: nn.Module) -> nn.Module:
    """
    Load NPZ weights into PyTorch model.
    
    Args:
        npz_path: Path to NPZ file
        model: PyTorch model to load weights into
        
    Returns:
        Model with loaded weights
    """
    # Load NPZ
    npz_data = np.load(npz_path)
    
    # Convert to state dict with shape alignment
    state_dict = {}
    model_state = model.state_dict()
    for name, param in model_state.items():
        if name not in npz_data.files:
            raise ValueError(f"Missing parameter in NPZ: {name}")
        np_value = npz_data[name]
        if np_value.size != param.numel():
            raise ValueError(
                f"Parameter size mismatch for {name}: NPZ has {np_value.size}, "
                f"model expects {param.numel()}")
        reshaped = np_value.astype(np.float32).reshape(param.shape)
        state_dict[name] = torch.from_numpy(reshaped)
    
    # Load into model
    model.load_state_dict(state_dict)
    
    logger.debug(f"Loaded model from NPZ: {npz_path}")
    return model


def compute_delta(global_model: nn.Module, local_model: nn.Module, 
                 save_path: Path) -> Dict[str, np.ndarray]:
    """
    Compute delta between local and global models.
    
    Delta = local_weights - global_weights
    
    Args:
        global_model: Global model (base)
        local_model: Locally trained model
        save_path: Path to save the delta NPZ file
        
    Returns:
        Dictionary mapping parameter names to delta arrays
    """
    global_state = global_model.state_dict()
    local_state = local_model.state_dict()
    
    # Compute deltas
    delta_dict = {}
    for name in global_state.keys():
        if name not in local_state:
            raise ValueError(f"Parameter {name} not found in local model")
        
        global_param = global_state[name].cpu().detach().numpy().astype(np.float32)
        local_param = local_state[name].cpu().detach().numpy().astype(np.float32)
        
        delta = local_param - global_param
        delta_dict[name] = delta
    
    # Save delta to NPZ
    save_path.parent.mkdir(parents=True, exist_ok=True)
    np.savez(save_path, **delta_dict)
    
    logger.info(f"Computed and saved delta to: {save_path}")
    return delta_dict


def compute_hash(npz_path: Path) -> str:
    """
    Compute SHA-256 hash of NPZ file.
    
    Args:
        npz_path: Path to NPZ file
        
    Returns:
        Hash string in format "sha256:..."
    """
    import hashlib
    
    with open(npz_path, 'rb') as f:
        file_bytes = f.read()
        hash_digest = hashlib.sha256(file_bytes).hexdigest()
        return f"sha256:{hash_digest}"


def load_npz_as_dict(npz_path: Path) -> Dict[str, np.ndarray]:
    """
    Load NPZ file as dictionary.
    
    Args:
        npz_path: Path to NPZ file
        
    Returns:
        Dictionary mapping parameter names to numpy arrays
    """
    npz_data = np.load(npz_path)
    return {name: npz_data[name] for name in npz_data.files}
