package org.example.session13_exercise03.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.mcp.client.McpClient;
import org.springframework.ai.mcp.client.transport.StdioClientTransport;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.function.Function;

@Configuration
public class McpToolRegistryConfig {

    private static final Logger log = LoggerFactory.getLogger(McpToolRegistryConfig.class);

    @Bean
    public McpClient postgresMcpClient() {
        log.info("Initializing PostgreSQL MCP Client");
        StdioClientTransport transport = new StdioClientTransport(
            StdioClientTransport.Builder.builder()
                .command("npx")
                .args("-y", "@modelcontextprotocol/server-postgres", 
                      "postgresql://localhost:5432/logistics_db")
                .build()
        );

        return McpClient.builder(transport)
            .build();
    }

    @Bean
    public McpClient filesystemMcpClient() {
        log.info("Initializing Filesystem MCP Client");
        StdioClientTransport transport = new StdioClientTransport(
            StdioClientTransport.Builder.builder()
                .command("npx")
                .args("-y", "@modelcontextprotocol/server-filesystem", 
                      "C:/data/logistics")
                .build()
        );

        return McpClient.builder(transport)
            .build();
    }

    @Bean
    public ChatClient chatClient(
            McpClient postgresMcpClient,
            McpClient filesystemMcpClient,
            Function<Object, Object> archiveOldLogsTool) {
        
        log.info("Building ChatClient with integrated tools");

        var postgresCallbacks = postgresMcpClient.toFunctionCallbacks();
        var fsCallbacks = filesystemMcpClient.toFunctionCallbacks();
        
        var namespacedPostgresCallbacks = postgresCallbacks.stream()
            .map(callback -> {
                String originalName = callback.getName();
                String namespacedName = "postgres_" + originalName;
                log.info("Namespaced PostgreSQL tool: {} -> {}", originalName, namespacedName);
                return callback.withName(namespacedName);
            })
            .toList();
        
        var namespacedFsCallbacks = fsCallbacks.stream()
            .map(callback -> {
                String originalName = callback.getName();
                String namespacedName = "fs_" + originalName;
                log.info("Namespaced Filesystem tool: {} -> {}", originalName, namespacedName);
                return callback.withName(namespacedName);
            })
            .toList();

        var customArchiveCallback = org.springframework.ai.model.function.FunctionCallback.builder()
            .function("archiveOldLogs", archiveOldLogsTool)
            .description("Archive old log files by compressing them into a ZIP file and deleting the original files. " +
                        "Input: logDirectoryPath (path to directory containing .log files), " +
                        "archiveZipName (name for the output ZIP file). " +
                        "Returns: archiveFilePath, filesArchivedCount, freedSpaceBytes, status.")
            .inputType(org.example.session13_exercise03.dto.ArchiveRequest.class)
            .build();

        log.info("Registered custom tool: archiveOldLogs");

        List<org.springframework.ai.model.function.FunctionCallback> allCallbacks = new java.util.ArrayList<>();
        allCallbacks.addAll(namespacedPostgresCallbacks);
        allCallbacks.addAll(namespacedFsCallbacks);
        allCallbacks.add(customArchiveCallback);

        log.info("Total tools registered: {} (PostgreSQL: {}, Filesystem: {}, Custom: 1)", 
            allCallbacks.size(), namespacedPostgresCallbacks.size(), namespacedFsCallbacks.size());

        log.info("Registered tool names:");
        allCallbacks.forEach(callback -> log.info("  - {}", callback.getName()));

        return ChatClient.builder()
            .defaultTools(allCallbacks)
            .build();
    }
}
