package com.zyl.zaiagent.tools;

import cn.hutool.core.io.FileUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.zyl.zaiagent.constant.FileConstant;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.io.File;

public class ResourceDownloadTool {

    @Tool(description = "Download a resource from a given URL")
    public String downloadResource(@ToolParam(description = "URL of the resource to download") String url, @ToolParam(description = "Name of the file to save the downloaded resource") String fileName) {
        String fileDir = FileConstant.FILE_SAVE_DIR + "/download";
        String filePath = fileDir + "/" + fileName;
        try {
            // 1. 创建目录
            FileUtil.mkdir(fileDir);

            // 2. 伪装成浏览器发起请求
            HttpResponse response = HttpRequest.get(url)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                    // 如果对方查得严，可能还需要加上 Referer（来源页），通常填主站域名
                    // .header("Referer", "https://www.codefather.cn/")
                    .execute();

            // 3. 检查状态码，如果是 200 才保存文件
            if (response.isOk()) {
                // 把响应的字节流写入文件
                FileUtil.writeBytes(response.bodyBytes(), new File(filePath));
                return "Resource downloaded successfully to: " + filePath;
            } else {
                return "Error downloading resource: Server returned status " + response.getStatus();
            }

        } catch (Exception e) {
            return "Error downloading resource: " + e.getMessage();
        }
    }
}