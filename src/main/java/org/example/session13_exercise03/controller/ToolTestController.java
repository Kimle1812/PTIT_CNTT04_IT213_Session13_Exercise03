package org.example.session13_exercise03.controller;

import org.example.session13_exercise03.dto.ArchiveRequest;
import org.example.session13_exercise03.dto.ArchiveResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.function.Function;

@RestController
@RequestMapping("/api/tools")
public class ToolTestController {

    private static final Logger log = LoggerFactory.getLogger(ToolTestController.class);

    @Autowired
    private Function<ArchiveRequest, ArchiveResponse> archiveOldLogsTool;

    @Autowired
    private ChatClient chatClient;

    @PostMapping("/archive")
    public ArchiveResponse testArchiveTool(@RequestBody ArchiveRequest request) {
        log.info("Testing archive tool with request: logDirectoryPath={}, archiveZipName={}", 
            request.getLogDirectoryPath(), request.getArchiveZipName());
        
        ArchiveResponse response = archiveOldLogsTool.apply(request);
        log.info("Archive tool response: status={}, filesArchived={}, freedSpace={}", 
            response.getStatus(), response.getFilesArchivedCount(), response.getFreedSpaceBytes());
        
        return response;
    }

    @PostMapping("/chat")
    public String testChatClient(@RequestBody String userMessage) {
        log.info("Testing ChatClient with message: {}", userMessage);
        
        String response = chatClient.prompt()
            .user(userMessage)
            .call()
            .content();
        
        log.info("ChatClient response: {}", response);
        return response;
    }

    @GetMapping("/info")
    public String getToolInfo() {
        return """
            {
              "customTools": ["archiveOldLogs"],
              "mcpServers": ["postgresMcpClient", "filesystemMcpClient"],
              "description": "This application integrates custom archive tool with PostgreSQL and Filesystem MCP servers. All tools are automatically registered with ChatClient using namespace prefixes to avoid name collisions."
            }
            """;
    }
}
