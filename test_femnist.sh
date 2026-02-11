#!/bin/bash

set -e

# Color codes
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

# Directories
WORKSPACE_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SERVER_DIR="$WORKSPACE_ROOT/fed-server"
CLIENT_DIR="$WORKSPACE_ROOT/pytorch_client"

print_header() {
    echo -e "${BLUE}========================================${NC}"
    echo -e "${BLUE}$1${NC}"
    echo -e "${BLUE}========================================${NC}"
}

print_success() {
    echo -e "${GREEN}✓ $1${NC}"
}

print_error() {
    echo -e "${RED}✗ $1${NC}"
}

print_info() {
    echo -e "${BLUE}ℹ $1${NC}"
}

# Parse arguments
NUM_CLIENTS=${1:-3}
MAX_ROUNDS=${2:-5}
USE_FEMNIST=${3:-true}

print_header "FEMNIST TEST WITH FEMNIST DATASET"

# Reset
print_info "Resetting system..."
./test_fedml.sh reset > /dev/null 2>&1 || true

# Update server config for CNN model
print_info "Configuring server for CNN model..."
sed -i.bak 's/fedml.model.type=linear/fedml.model.type=cnn/' "$SERVER_DIR/src/main/resources/application.properties"
print_success "Server configured for CNN model"

# Build server
print_info "Building server..."
cd "$SERVER_DIR"
if ./gradlew build -q; then
    print_success "Server build successful"
else
    print_error "Server build failed"
    exit 1
fi

# Start server
print_info "Starting server..."
nohup ./gradlew bootRun > "$SERVER_DIR/server.log" 2>&1 &
SERVER_PID=$!
print_info "Server PID: $SERVER_PID"

# Wait for server
print_info "Waiting for server to start..."
for i in {1..15}; do
    if curl -s http://localhost:8080/health > /dev/null 2>&1; then
        print_success "Server is ready!"
        break
    fi
    echo -n "."
    sleep 1
done

# Setup Python
cd "$CLIENT_DIR"
print_info "Setting up Python environment..."
if [ ! -d "venv" ]; then
    python3 -m venv venv
fi
source venv/bin/activate
pip install -q -r requirements.txt
print_success "Python environment ready"

# Run clients with FEMNIST
print_header "RUNNING $NUM_CLIENTS CLIENTS WITH FEMNIST ($MAX_ROUNDS rounds)"

echo ""
print_info "Downloading FEMNIST dataset (this may take a moment on first run)..."
python run_clients.py --num-clients "$NUM_CLIENTS" --max-rounds "$MAX_ROUNDS" --use-femnist

# Collect logs
print_info "Collecting logs..."
mkdir -p ../test_logs
for f in client-*.log; do
    if [ -f "$f" ]; then
        cp "$f" ../test_logs/"$f"_femnist_$(date +%Y%m%d_%H%M%S)
    fi
done

# Stop server
print_info "Stopping server..."
kill $SERVER_PID 2>/dev/null || true

# Restore server config
print_info "Restoring server config..."
sed -i.bak 's/fedml.model.type=cnn/fedml.model.type=linear/' "$SERVER_DIR/src/main/resources/application.properties"
rm -f "$SERVER_DIR/src/main/resources/application.properties.bak"

print_header "FEMNIST TEST COMPLETE"
print_success "Test finished successfully!"
print_info "Check logs in: ../test_logs/"

