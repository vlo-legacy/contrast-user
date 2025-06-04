package vn.f19.contrast.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class FileUrlUtils {

    @Value("${file.endpoint}")
    private String fileEndpoint;

    public String buildFileUrl(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return null;
        }
        
        return String.format("%s?filePath=%s", fileEndpoint, filePath);
    }
} 