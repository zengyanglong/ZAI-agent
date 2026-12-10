package com.zyl.zimagesearchmcp.tools;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ImageSearchTool {

    // 请替换为你自己的开发者 ID 和 KEY
    private static final String API_ID = "10024510";
    private static final String API_KEY = "";

    // 接口地址
    private static final String API_URL = "https://cn.apihz.cn/api/img/apihzimgbaidu.php";

    @Tool(description = "Search images from web by keyword. Returns a list of image URLs.")
    public String searchImage(
            @ToolParam(description = "The search query keyword. Max 100 characters.") String query) {
        try {
            return String.join(",", searchImages(query, 1, 10)); // 默认返回第一页的10张图
        } catch (Exception e) {
            return "Error search image: " + e.getMessage();
        }
    }

    /**
     * 搜索图片列表
     *
     * @param query 搜索关键词
     * @param page  页码
     * @param limit 返回数量
     * @return 图片链接列表
     */
    public List<String> searchImages(String query, int page, int limit) {
        Map<String, Object> params = new HashMap<>();

        // 1. 必填参数：开发者身份
        params.put("id", API_ID);
        params.put("key", API_KEY);

        // 2. 搜索参数
        if (StrUtil.isNotBlank(query)) {
            params.put("words", query); // 接口会自动处理 URL 编码
        }
        params.put("page", page);
        params.put("limit", limit);

        // 3. 返回源：1=百度预览图（必定存在），2=图片源地址（可能失效），3=同时返回
        params.put("type", 1);

        // 发送 GET 请求
        String response = HttpUtil.createGet(API_URL)
                .form(params) // form 方法会自动将参数拼接到 URL 并进行 URL 编码
                .execute()
                .charset("UTF-8") // 文档强调编码为 UTF8
                .body();

        // 解析响应
        JSONObject jsonObject = JSONUtil.parseObj(response);

        // 判断状态码
        if (jsonObject.getInt("code") != 200) {
            throw new RuntimeException("API Error: " + jsonObject.getStr("msg"));
        }

        // 获取结果集 res
        JSONArray resArray = jsonObject.getJSONArray("res");
        if (resArray == null || resArray.isEmpty()) {
            return List.of("No images found for: " + query);
        }

        // 转换为字符串列表
        return resArray.stream()
                .map(Object::toString)
                .collect(Collectors.toList());
    }
}