#!/bin/bash

set -e

# Color codes for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Directories
WORKSPACE_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SERVER_DIR="$WORKSPACE_ROOT/fed-server"
CLIENT_DIR="$WORKSPACE_ROOT/pytorch_client"
DATA_DIR="$SERVER_DIR/data"
VENV_DIR="$CLIENT_DIR/venv"

# Log file
LOG_DIR="$WORKSPACE_ROOT/test_logs"
RUN_TIMESTAMP=$(date +%Y%m%d_%H%M%S)
TEST_LOG="$LOG_DIR/test_run_$RUN_TIMESTAMP.log"

# Functions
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

print_warning() {
    echo -e "${YELLOW}⚠ $1${NC}"
}

print_info() {
    echo -e "${BLUE}ℹ $1${NC}"
}

log_and_print() {
    echo "$1" | tee -a "$TEST_LOG"
}

# Reset function
reset() {
    print_header "RESETTING FEDML SYSTEM"
    
    print_info "Creating log directory..."
    mkdir -p "$LOG_DIR"
    
    print_info "Cleaning server data directory..."
    if [ -d "$DATA_DIR" ]; then
        rm -rf "$DATA_DIR"
        print_success "Deleted $DATA_DIR"
    else
        print_info "No server data directory found (first run)"
    fi
    
    print_info "Cleaning client state files..."
    cd "$CLIENT_DIR"
    if [ -f "client_state.json" ]; then
        rm -f "client_state.json"
        print_success "Deleted client_state.json"
    fi
    
    # Clean per-client state files
    for f in client_state_*.json; do
        if [ -f "$f" ]; then
            rm -f "$f"
            print_success "Deleted $f"
        fi
    done
    
    print_info "Cleaning client models cache..."
    if [ -d "models" ]; then
        rm -rf "models"
        print_success "Deleted models cache"
    fi
    
    print_info "Cleaning server build..."
    cd "$SERVER_DIR"
    ./gradlew clean > /dev/null 2>&1 || true
    print_success "Cleaned server build"
    
    print_success "Reset complete!"
    echo ""
}

# Build function
build_server() {
    print_header "BUILDING SERVER"
    
    cd "$SERVER_DIR"
    print_info "Running gradlew build..."
    
    if ./gradlew build -q; then
        print_success "Server build successful"
    else
        print_error "Server build failed"
        return 1
    fi
    echo ""
}

# Start server function
start_server() {
    print_header "STARTING SERVER"
    
    cd "$SERVER_DIR"
    print_info "Starting Spring Boot server..."
    print_info "Server will run in background. Logs: $SERVER_DIR/server.log"
    
    # Start server in background and capture PID
    nohup ./gradlew bootRun > "$SERVER_DIR/server.log" 2>&1 &
    SERVER_PID=$!
    
    print_info "Server PID: $SERVER_PID"
    print_info "Waiting for server to start (checking for 10 seconds)..."
    
    # Wait for server to be ready
    for i in {1..10}; do
        if curl -s http://localhost:8080/health > /dev/null 2>&1; then
            print_success "Server is ready!"
            echo ""
            return 0
        fi
        echo -n "."
        sleep 1
    done
    
    print_warning "Server health check failed, but continuing anyway..."
    print_info "(Server may need more time to start)"
    sleep 3
    echo ""
}

# Setup Python environment
setup_python() {
    print_header "SETTING UP PYTHON ENVIRONMENT"
    
    cd "$CLIENT_DIR"
    
    # Check if venv exists
    if [ ! -d "$VENV_DIR" ]; then
        print_info "Creating Python virtual environment..."
        python3 -m venv venv
        print_success "Virtual environment created"
    else
        print_info "Virtual environment already exists"
    fi
    
    print_info "Activating virtual environment and installing requirements..."
    source venv/bin/activate
    pip install -q -r requirements.txt
    print_success "Python dependencies installed"
    echo ""
}

# Run clients function
run_clients() {
    local num_clients=${1:-3}
    local max_rounds=${2:-5}
    
    print_header "RUNNING CLIENTS"
    
    cd "$CLIENT_DIR"
    source venv/bin/activate
    
    print_info "Running $num_clients clients for up to $max_rounds rounds..."
    echo ""
    
    if python run_clients.py --num-clients "$num_clients" --max-rounds "$max_rounds"; then
        print_success "Clients completed successfully"
    else
        print_error "Clients exited with error"
        return 1
    fi
    echo ""
}

# Collect logs function
collect_logs() {
    print_header "COLLECTING LOGS"
    
    cd "$CLIENT_DIR"
    
    print_info "Copying client logs..."
    for f in client-*.log; do
        if [ -f "$f" ]; then
            cp "$f" "$LOG_DIR/${f}.${RUN_TIMESTAMP}"
            print_success "Copied $f"
        fi
    done
    
    print_info "Copying server log..."
    if [ -f "$SERVER_DIR/server.log" ]; then
        cp "$SERVER_DIR/server.log" "$LOG_DIR/server.log.${RUN_TIMESTAMP}"
        print_success "Copied server.log"
    fi
    
    print_info "All logs stored in: $LOG_DIR"
    echo ""
}

# Kill server function
kill_server() {
    if [ ! -z "$SERVER_PID" ]; then
        print_info "Stopping server (PID: $SERVER_PID)..."
        kill $SERVER_PID 2>/dev/null || true
        sleep 2
        print_success "Server stopped"
    fi
}

# Usage
usage() {
    cat << EOF
${BLUE}FedML Test Script${NC}

Usage: $0 [COMMAND] [OPTIONS]

Commands:
    reset               Clean all data and rebuild (no test run)
    test                Full test: reset → build → start server → run clients
    test-only           Run clients against existing server (no reset/build)
    server              Start server only (no reset/build)
    help                Show this help message

Options for 'test' and 'test-only':
    --num-clients N     Number of clients to run (default: 3)
    --max-rounds N      Maximum rounds (default: 5)

Examples:
    $0 reset                                    # Clean everything
    $0 test                                     # Full test run
    $0 test --num-clients 5 --max-rounds 10    # Full test with custom params
    $0 test-only --num-clients 2               # Run clients only

EOF
}

# Main
main() {
    COMMAND=${1:-help}
    NUM_CLIENTS=3
    MAX_ROUNDS=5
    
    # Parse additional arguments
    shift || true
    while [[ $# -gt 0 ]]; do
        case $1 in
            --num-clients)
                NUM_CLIENTS="$2"
                shift 2
                ;;
            --max-rounds)
                MAX_ROUNDS="$2"
                shift 2
                ;;
            *)
                print_error "Unknown option: $1"
                usage
                exit 1
                ;;
        esac
    done
    
    case $COMMAND in
        reset)
            mkdir -p "$LOG_DIR"
            exec &> >(tee -a "$TEST_LOG")
            reset
            ;;
        test)
            mkdir -p "$LOG_DIR"
            exec &> >(tee -a "$TEST_LOG")
            
            reset
            build_server || exit 1
            start_server || exit 1
            setup_python
            run_clients "$NUM_CLIENTS" "$MAX_ROUNDS" || true
            collect_logs
            kill_server
            
            print_header "TEST COMPLETE"
            print_info "Full test log: $TEST_LOG"
            print_info "Detailed logs in: $LOG_DIR"
            ;;
        test-only)
            mkdir -p "$LOG_DIR"
            exec &> >(tee -a "$TEST_LOG")
            
            setup_python
            run_clients "$NUM_CLIENTS" "$MAX_ROUNDS" || true
            collect_logs
            
            print_header "TEST COMPLETE"
            print_info "Full test log: $TEST_LOG"
            ;;
        server)
            mkdir -p "$LOG_DIR"
            exec &> >(tee -a "$TEST_LOG")
            
            build_server || exit 1
            start_server
            
            print_info "Server running. Press Ctrl+C to stop."
            wait $SERVER_PID
            ;;
        help|--help|-h)
            usage
            ;;
        *)
            print_error "Unknown command: $COMMAND"
            usage
            exit 1
            ;;
    esac
}

# Run main
main "$@"
