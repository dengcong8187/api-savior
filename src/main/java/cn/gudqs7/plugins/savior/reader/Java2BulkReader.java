package cn.gudqs7.plugins.savior.reader;

import cn.gudqs7.plugins.common.consts.CommonConst;
import cn.gudqs7.plugins.common.consts.MapKeyConstant;
import cn.gudqs7.plugins.common.enums.FieldType;
import cn.gudqs7.plugins.common.enums.PluginSettingEnum;
import cn.gudqs7.plugins.common.pojo.ReadOnlyMap;
import cn.gudqs7.plugins.common.pojo.resolver.CommentInfo;
import cn.gudqs7.plugins.common.pojo.resolver.StructureAndCommentInfo;
import cn.gudqs7.plugins.common.util.PluginSettingHelper;
import cn.gudqs7.plugins.common.util.StringTool;
import cn.gudqs7.plugins.savior.pojo.PostmanKvInfo;
import cn.gudqs7.plugins.savior.theme.Theme;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * @author WQ
 * @date 2022/4/4
 */
public class Java2BulkReader extends AbstractJsonReader<List<PostmanKvInfo>> {

    public static final String FINAL_DEFAULT_OBJECT_EXAMPLE = "{}";

    public Java2BulkReader(Theme theme) {
        super(theme);
    }

    @Override
    protected List<PostmanKvInfo> afterRead(StructureAndCommentInfo structureAndCommentInfo, Map<String, Object> data) {
        Map<String, Object> map = getFromData(data, "map");
        boolean removeRequestBody = getFromData(data, "removeRequestBody", false);
        if (removeRequestBody) {
            Object key = map.remove(MapKeyConstant.HAS_REQUEST_BODY);
            if (key != null) {
                map.remove(key.toString());
            }
        }
        return getBulkList(map, "");
    }

    @Override
    protected List<PostmanKvInfo> handleReturnNull() {
        return null;
    }

    private List<PostmanKvInfo> getBulkList(Map<String, Object> json, String prefix) {
        if (json == null || json.isEmpty()) {
            return new ArrayList<>();
        }
        List<PostmanKvInfo> kvList = new ArrayList<>();
        for (Map.Entry<String, Object> entry : json.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            handleKeyValue(prefix, kvList, key, value);
        }
        return kvList;
    }

    private void handleKeyValue(String prefix, List<PostmanKvInfo> kvList, String key, Object value) {
        if (value instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) value;
            if (map.isEmpty()) {
                kvList.add(kv(prefix + key, FINAL_DEFAULT_OBJECT_EXAMPLE, "", true));
            } else {
                List<PostmanKvInfo> mapKvList = getBulkList(map, prefix + key + ".");
                kvList.addAll(mapKvList);
            }
        } else if (value instanceof List) {
            List list = (List) value;
            if (handleSimpleList(kvList, prefix, key, list)) {
                return;
            }
            for (int i = 0; i < list.size(); i++) {
                Object obj = list.get(i);
                handleKeyValue(prefix, kvList, key + "[" + i + "]", obj);
            }
        } else if (value instanceof Object[]) {
            Object[] array = (Object[]) value;
            if (handleSimpleList(kvList, prefix, key, Arrays.asList(array))) {
                return;
            }
            for (int i = 0; i < array.length; i++) {
                handleKeyValue(prefix, kvList, key + "[" + i + "]", array[i]);
            }
        } else {
            if (value instanceof StructureAndCommentInfo) {
                kvList.add(getLeafKv(prefix + key, (StructureAndCommentInfo) value));
            } else if (value == null || value.getClass() == Object.class) {
                kvList.add(kv(prefix + key, FINAL_DEFAULT_OBJECT_EXAMPLE, "", true));
            }
        }
    }

    /**
     * 元素均为普通类型的集合, 合并为一个逗号拼接的参数, 如 voucherStatusList=1,2
     * 元素为对象/文件/嵌套集合时无法用逗号表达, 返回 false 由调用方按索引展开
     */
    private boolean handleSimpleList(List<PostmanKvInfo> kvList, String prefix, String key, List list) {
        if (list.isEmpty()) {
            return false;
        }
        List<String> valueList = new ArrayList<>(list.size());
        PostmanKvInfo firstKv = null;
        for (Object obj : list) {
            if (!(obj instanceof StructureAndCommentInfo)) {
                return false;
            }
            StructureAndCommentInfo structureAndCommentInfo = (StructureAndCommentInfo) obj;
            // 容器嵌套超过一层时, 元素本身还是容器, 无法拼接
            if (!structureAndCommentInfo.isLeaf() || structureAndCommentInfo.getContainerTypeCodes().size() > 1) {
                return false;
            }
            PostmanKvInfo leafKv = getLeafKv(prefix + key, structureAndCommentInfo);
            if (StringUtils.isNotBlank(leafKv.getSrc())) {
                return false;
            }
            valueList.add(leafKv.getValue());
            if (firstKv == null) {
                firstKv = leafKv;
            }
        }
        kvList.add(kv(prefix + key, String.join(",", valueList), firstKv.getDescription(), firstKv.isDisabled()));
        return true;
    }

    private PostmanKvInfo getLeafKv(String key, StructureAndCommentInfo structureAndCommentInfo) {
        Integer fieldTypeCode = structureAndCommentInfo.getFieldTypeCode();
        CommentInfo commentInfo = structureAndCommentInfo.getCommentInfo();
        String desc = "";
        String example = FINAL_DEFAULT_OBJECT_EXAMPLE;
        boolean required = false;
        if (commentInfo != null) {
            desc = StringTool.removeMd(commentInfo.getValue(desc));
            desc = desc.replaceAll(CommonConst.BREAK_LINE, "\n");
            Object exampleVal = getBaseExampleVal(structureAndCommentInfo);
            if (exampleVal != null) {
                example = String.valueOf(exampleVal);
            }
            required = commentInfo.isRequired(false);
        }
        if (FieldType.FILE.getType().equals(fieldTypeCode)) {
            return kvFile(key, example, desc, !required);
        }
        return kv(key, example, desc, !required);
    }

    private PostmanKvInfo kv(String key, String value, String desc, boolean disabled) {
        PostmanKvInfo postmanKvInfo = new PostmanKvInfo();
        postmanKvInfo.setKey(key);
        postmanKvInfo.setValue(value);
        postmanKvInfo.setDescription(desc);
        postmanKvInfo.setType("text");
        postmanKvInfo.setDisabled(disabled);
        return postmanKvInfo;
    }

    private PostmanKvInfo kvFile(String key, String example, String desc, boolean disabled) {
        if (StringUtils.isBlank(example)) {
            example = "/" + desc + ".txt";
        }
        String projectPath = "project";
        if (project != null && project.getBasePath() != null) {
            projectPath = project.getBasePath();
        }

        String os = System.getProperty("os.name");
        String home = System.getProperty("user.home");
        boolean windows = os != null && os.contains("Windows");
        if (windows) {
            example = "/" + example;
            home = home.replaceAll("\\\\", "/");
        }
        String desktopPath = home + "/Desktop";
        String downloadPath = home + "/Downloads";

        // get var from config
        if (PluginSettingHelper.configExists()) {
            desktopPath = PluginSettingHelper.getConfigItem(PluginSettingEnum.DEFAULT_DESKTOP_PATH, desktopPath);
            downloadPath = PluginSettingHelper.getConfigItem(PluginSettingEnum.DEFAULT_DOWNLOAD_PATH, downloadPath);
            projectPath = PluginSettingHelper.getConfigItem(PluginSettingEnum.DEFAULT_PROJECT_PATH, projectPath);
        }

        example = example.replaceAll("\\$\\{desktop}", desktopPath);
        example = example.replaceAll("\\$\\{download}", downloadPath);
        example = example.replaceAll("\\$\\{project}", projectPath);
        PostmanKvInfo postmanKvInfo = new PostmanKvInfo();
        postmanKvInfo.setKey(key);
        postmanKvInfo.setSrc(example);
        postmanKvInfo.setDescription(desc);
        postmanKvInfo.setType("file");
        postmanKvInfo.setDisabled(disabled);
        return postmanKvInfo;
    }

    @Override
    protected Object getJsonMapVal(StructureAndCommentInfo structureAndCommentInfo, Map<String, Object> data, ReadOnlyMap parentData) {
        return structureAndCommentInfo;
    }
}
