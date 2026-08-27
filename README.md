# Session13_Exercise03 - Custom Java Tool & Multi-Server MCP Integration

## Overview
This Spring Boot application demonstrates the integration of custom Java tools with multiple MCP (Model Context Protocol) servers into Spring AI's ChatClient. The project includes a custom log archiving tool and integrates PostgreSQL and Filesystem MCP servers.

## Features
- **Custom Tool**: `archiveOldLogsTool` - Compresses old log files into ZIP archives and deletes original files
- **MCP Integration**: PostgreSQL and Filesystem MCP servers with automatic tool registration
- **Tool Name Collision Handling**: Namespace prefixes (`postgres_`, `fs_`) to avoid conflicts
- **Spring AI ChatClient**: Unified interface for all tools

## Project Structure
```
src/main/java/org/example/session13_exercise03/
├── config/
│   ├── ArchiveOldLogsToolConfig.java    # Custom tool bean definition
│   └── McpToolRegistryConfig.java       # MCP client & ChatClient configuration
├── controller/
│   └── ToolTestController.java          # REST endpoints for testing
├── dto/
│   ├── ArchiveRequest.java              # Input DTO for archive tool
│   └── ArchiveResponse.java             # Output DTO for archive tool
└── Session13Exercise03Application.java # Main application class
```

## Prerequisites
- Java 17+
- Node.js (for MCP servers)
- PostgreSQL database (optional, for PostgreSQL MCP server)
- OpenAI API Key

## Setup Instructions

### 1. Configure OpenAI API Key
Set your OpenAI API key as an environment variable:
```bash
# Windows (PowerShell)
$env:OPENAI_API_KEY="your-openai-api-key"

# Windows (CMD)
set OPENAI_API_KEY=your-openai-api-key

# Linux/Mac
export OPENAI_API_KEY="your-openai-api-key"
```

Or update `src/main/resources/application.properties`:
```properties
spring.ai.openai.api-key=your-actual-api-key
```

### 2. Install MCP Servers
```bash
npm install -g @modelcontextprotocol/server-postgres
npm install -g @modelcontextprotocol/server-filesystem
```

### 3. Configure MCP Servers (Optional)
Update `McpToolRegistryConfig.java` if your MCP servers run on different ports or paths:
- PostgreSQL: Update connection string in `postgresMcpClient()`
- Filesystem: Update allowed directory in `filesystemMcpClient()`

### 4. Build the Project
```bash
./gradlew clean build
```

### 5. Run the Application
```bash
./gradlew bootRun
```

The application will start on `http://localhost:8080`

## API Endpoints

### Test Custom Archive Tool
```bash
POST http://localhost:8080/api/tools/archive
Content-Type: application/json

{
  "logDirectoryPath": "C:/data/logistics/logs",
  "archiveZipName": "logs_backup_2024"
}
```

**Response:**
```json
{
  "archiveFilePath": "C:/data/logistics/archives/logs_backup_2024.zip",
  "filesArchivedCount": 5,
  "freedSpaceBytes": 1024000,
  "status": "SUCCESS",
  "message": "Archive created successfully"
}
```

### Test ChatClient with All Tools
```bash
POST http://localhost:8080/api/tools/chat
Content-Type: text/plain

Please archive the logs in C:/data/logistics/logs and name the archive backup_logs
```

### Get Tool Information
```bash
GET http://localhost:8080/api/tools/info
```

## Custom Tool Details

### ArchiveOldLogsTool
- **Input**: `ArchiveRequest` with `logDirectoryPath` and `archiveZipName`
- **Output**: `ArchiveResponse` with:
  - `archiveFilePath`: Path to created ZIP file
  - `filesArchivedCount`: Number of files compressed
  - `freedSpaceBytes`: Disk space freed in bytes
  - `status`: SUCCESS, WARNING, or ERROR
  - `message`: Detailed status message

### Features
- Compresses all `.log` files from specified directory
- Creates ZIP archive in `C:/data/logistics/archives/`
- Deletes original log files after successful compression
- Handles IO exceptions gracefully
- Logs all operations via SLF4J

## MCP Tool Integration

### Tool Name Collision Handling
The application automatically adds namespace prefixes to avoid conflicts:
- PostgreSQL tools: `postgres_*`
- Filesystem tools: `fs_*`
- Custom tools: No prefix (unique names)

### Startup Logs
On application startup, you'll see logs showing:
```
Initializing PostgreSQL MCP Client
Initializing Filesystem MCP Client
Building ChatClient with integrated tools
Namespaced PostgreSQL tool: query -> postgres_query
Namespaced Filesystem tool: read_file -> fs_read_file
Registered custom tool: archiveOldLogs
Total tools registered: X (PostgreSQL: Y, Filesystem: Z, Custom: 1)
Registered tool names:
  - postgres_query
  - fs_read_file
  - archiveOldLogs
```

## Testing the Archive Tool

### 1. Create Test Log Files
```bash
mkdir C:\data\logistics\logs
echo "Test log 1" > C:\data\logistics\logs\app1.log
echo "Test log 2" > C:\data\logistics\logs\app2.log
echo "Test log 3" > C:\data\logistics\logs\app3.log
```

### 2. Call the Archive Endpoint
```bash
curl -X POST http://localhost:8080/api/tools/archive \
  -H "Content-Type: application/json" \
  -d "{\"logDirectoryPath\":\"C:/data/logistics/logs\",\"archiveZipName\":\"test_backup\"}"
```

### 3. Verify Results
- Check `C:/data/logistics/archives/test_backup.zip` exists
- Verify original log files are deleted
- Check console logs for operation details

## Troubleshooting

### MCP Server Connection Issues
- Ensure Node.js is installed and MCP servers are available
- Check MCP server commands in `McpToolRegistryConfig.java`
- Verify network connectivity to MCP servers

### OpenAI API Errors
- Verify API key is set correctly
- Check API key has sufficient credits
- Ensure model name is correct (default: gpt-4o)

### Archive Tool Errors
- Ensure log directory exists and is accessible
- Verify write permissions for archive directory
- Check disk space availability

## Configuration Files

### application.properties
```properties
spring.ai.openai.api-key=${OPENAI_API_KEY}
spring.ai.openai.chat.options.model=gpt-4o
spring.ai.openai.chat.options.temperature=0.7
logging.level.org.example.session13_exercise03=DEBUG
logging.level.org.springframework.ai=DEBUG
```

### build.gradle
Key dependencies:
- `spring-ai-openai-spring-boot-starter`
- `spring-ai-mcp-server-spring-boot-starter`
- `lombok` for DTOs

## License
This is a educational project for Session 13 Exercise 03.
