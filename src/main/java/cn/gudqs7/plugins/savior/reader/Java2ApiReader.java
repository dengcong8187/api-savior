package cn.gudqs7.plugins.savior.reader;

import cn.gudqs7.plugins.common.base.reader.AbstractReader;
import cn.gudqs7.plugins.common.enums.StructureType;
import cn.gudqs7.plugins.common.pojo.ReadOnlyMap;
import cn.gudqs7.plugins.common.pojo.resolver.CommentInfo;
import cn.gudqs7.plugins.common.pojo.resolver.StructureAndCommentInfo;
import cn.gudqs7.plugins.common.util.IndexIncrementUtil;
import cn.gudqs7.plugins.common.util.StringTool;
import cn.gudqs7.plugins.savior.pojo.FieldLevelInfo;
import cn.gudqs7.plugins.savior.pojo.FieldMemoInfo;
import cn.gudqs7.plugins.savior.theme.Theme;
import com.intellij.psi.PsiClass;
import org.apache.commons.lang3.StringUtils;

import java.util.*;

/**
 * @author WQ
 * @date 2022/4/4
 */
public class Java2ApiReader extends AbstractReader<FieldMemoInfo, Map<String, List<FieldLevelInfo>>> {

    private static final String LEVEL_MAP = "levelMap";
    private static final String LEVEL_OFFSET_MAP = "levelOffsetMap";

    private final Theme theme;

    public Java2ApiReader(Theme theme) {
        this.theme = theme;
    }

    @Override
    protected void beforeRead(StructureAndCommentInfo structureAndCommentInfo, Map<String, Object> data) {
        Map<String, List<FieldLevelInfo>> levelMap = new TreeMap<>(Comparator.comparingInt(Integer::parseInt));
        data.put(LEVEL_MAP, levelMap);
        Map<StructureAndCommentInfo, Integer> levelOffsetMap = new IdentityHashMap<>();
        collectLevelOffset(structureAndCommentInfo, 0, levelOffsetMap);
        data.put(LEVEL_OFFSET_MAP, levelOffsetMap);
    }

    /**
     * 记录每个节点需要上移的层级数: 被打散的方法参数会被去掉, 其子字段提升到与该参数同级
     * 单个参数时层级为 0(表格本就不展示该参数), 子字段无需上移
     */
    private void collectLevelOffset(StructureAndCommentInfo structureAndCommentInfo, int offset, Map<StructureAndCommentInfo, Integer> levelOffsetMap) {
        if (structureAndCommentInfo == null) {
            return;
        }
        levelOffsetMap.put(structureAndCommentInfo, offset);
        int childOffset = offset;
        Integer level = structureAndCommentInfo.getLevel();
        if (level != null && level > 0 && isBreakUpParam(structureAndCommentInfo)) {
            childOffset = offset + 1;
        }
        for (StructureAndCommentInfo child : structureAndCommentInfo.getChildren().values()) {
            collectLevelOffset(child, childOffset, levelOffsetMap);
        }
    }

    private boolean isBreakUpParam(StructureAndCommentInfo structureAndCommentInfo) {
        return StructureType.PSI_PARAM.getType().equals(structureAndCommentInfo.getType())
                && theme.isBreakUpParam(structureAndCommentInfo);
    }

    @Override
    protected Map<String, List<FieldLevelInfo>> afterRead(StructureAndCommentInfo structureAndCommentInfo, Map<String, Object> data) {
        return getFromData(data, LEVEL_MAP);
    }

    @Override
    protected void beforeLoop(StructureAndCommentInfo structureAndCommentInfo, Map<String, Object> loopData, Map<String, Object> data, ReadOnlyMap parentData) {
        List<FieldMemoInfo> fieldList = new ArrayList<>();
        loopData.put("fieldList", fieldList);
        Integer type = structureAndCommentInfo.getType();
        CommentInfo commentInfo = structureAndCommentInfo.getCommentInfo();
        String clazzDesc = "";
        String clazzTypeName = "";
        String classQname = "";
        switch (StructureType.of(type)) {
            case PSI_CLASS:
            case PSI_FIELD:
            case PSI_PARAM:
            case PSI_RETURN:
                clazzDesc = commentInfo.getValue("");
                clazzTypeName = structureAndCommentInfo.getOriginalFieldType();
                PsiClass psiClass = structureAndCommentInfo.getPsiClass();
                if (psiClass != null) {
                    classQname = psiClass.getQualifiedName();
                }
                break;
            case PSI_PARAM_LIST:
                clazzTypeName = "Params";
                clazzDesc = "接口参数列表";
                break;
            default:
                break;
        }
        if (clazzTypeName != null) {
            clazzTypeName = StringTool.replaceMd(clazzTypeName);
        }
        clazzDesc = StringTool.replaceMd(clazzDesc);
        loopData.put("clazzTypeName", clazzTypeName);
        loopData.put("clazzDesc", clazzDesc);
        loopData.put("classQname", classQname);
    }

    @Override
    protected void beforeLoop0(StructureAndCommentInfo structureAndCommentInfo, StructureAndCommentInfo parentStructureAndCommentInfo, Map<String, Object> data, ReadOnlyMap parentData) {

    }

    @Override
    protected void inLoop(StructureAndCommentInfo structureAndCommentInfo, FieldMemoInfo leafData, Map<String, Object> loopData, Map<String, Object> data, ReadOnlyMap parentData) {
        List<FieldMemoInfo> fieldList = getFromData(loopData, "fieldList");
        fieldList.add(leafData);
        loopData.put("level", structureAndCommentInfo.getLevel());
    }

    @Override
    protected void afterLoop(StructureAndCommentInfo structureAndCommentInfo, Map<String, Object> data, ReadOnlyMap parentData, Map<String, Object> loopData, FieldMemoInfo leafData, boolean leaf) {
        List<FieldMemoInfo> fieldList = getFromData(loopData, "fieldList");
        if (fieldList.size() > 0) {
            Map<String, List<FieldLevelInfo>> levelMap = getFromData(data, "levelMap");
            int level = (int) loopData.get("level");
            String clazzDesc = getFromData(loopData, "clazzDesc");
            String clazzTypeName = getFromData(loopData, "clazzTypeName");
            String classQname = getFromData(loopData, "classQname");
            String parentClazzTypeName = parentData.get("clazzTypeName", "");
            FieldLevelInfo fieldLevelInfo = new FieldLevelInfo();
            fieldLevelInfo.setLevel(level);
            fieldLevelInfo.setParentClazzTypeName(parentClazzTypeName);
            fieldLevelInfo.setClazzTypeName(clazzTypeName);
            fieldLevelInfo.setClazzDesc(clazzDesc);
            fieldLevelInfo.setClazzQname(classQname);
            fieldLevelInfo.setFieldList(fieldList);
            String levelStr = String.valueOf(level);
            List<FieldLevelInfo> list = levelMap.computeIfAbsent(levelStr, integer -> new ArrayList<>());
            list.add(fieldLevelInfo);
            levelMap.put(levelStr, list);
        }
    }

    @Override
    protected FieldMemoInfo readLeaf(StructureAndCommentInfo structureAndCommentInfo, Map<String, Object> data, ReadOnlyMap parentData) {
        if (isBreakUpParam(structureAndCommentInfo)) {
            // 该参数已打散到外层, 不再单独成行, 其子字段在下方循环中处理
            return null;
        }
        String fieldName = structureAndCommentInfo.getFieldName();
        CommentInfo commentInfo = structureAndCommentInfo.getCommentInfo();
        if (commentInfo != null) {
            boolean required = commentInfo.isRequired(false);
            String fieldDesc = commentInfo.getValue("");
            String notes = commentInfo.getNotes("");
            fieldName = commentInfo.getName(fieldName);
            if (StringUtils.isNotBlank(fieldDesc)) {
                fieldDesc = StringTool.replaceMd(fieldDesc);
            }
            if (StringUtils.isNotBlank(notes)) {
                notes = StringTool.replaceMd(notes);
            }
            String fieldTypeName = structureAndCommentInfo.getFieldType();
            Integer fieldTypeCode = structureAndCommentInfo.getFieldTypeCode();
            String originalFieldType = structureAndCommentInfo.getOriginalFieldType();
            Integer originalFieldTypeCode = structureAndCommentInfo.getOriginalFieldTypeCode();
            if (StringUtils.isNotBlank(fieldTypeName)) {
                fieldTypeName = StringTool.replaceMd(fieldTypeName);
            }
            int level = getDisplayLevel(structureAndCommentInfo, data);

            int index = IndexIncrementUtil.getIndex();
            FieldMemoInfo fieldMemoInfo = new FieldMemoInfo();
            fieldMemoInfo.setIndex(index);
            fieldMemoInfo.setLevel(level);
            fieldMemoInfo.setFieldName(fieldName);
            fieldMemoInfo.setFieldTypeName(fieldTypeName);
            fieldMemoInfo.setOriginalFieldTypeName(originalFieldType);
            fieldMemoInfo.setFieldTypeCode(fieldTypeCode);
            fieldMemoInfo.setOriginalFieldTypeCode(originalFieldTypeCode);

            fieldMemoInfo.setRequired(required);
            fieldMemoInfo.setFieldDesc(fieldDesc);
            fieldMemoInfo.setNotes(notes);
            fieldMemoInfo.setLevelPrefix(getLevelStr(level));
            return fieldMemoInfo;
        }

        return null;
    }

    @Override
    protected Map<String, List<FieldLevelInfo>> handleReturnNull() {
        return new HashMap<>(2);
    }

    private int getDisplayLevel(StructureAndCommentInfo structureAndCommentInfo, Map<String, Object> data) {
        Map<StructureAndCommentInfo, Integer> levelOffsetMap = getFromData(data, LEVEL_OFFSET_MAP, Collections.emptyMap());
        Integer level = structureAndCommentInfo.getLevel();
        if (level == null) {
            level = 1;
        }
        Integer offset = levelOffsetMap.get(structureAndCommentInfo);
        return offset == null ? level : level - offset;
    }

    private String getLevelStr(int level) {
        if (level < 2) {
            return "";
        } else {
            StringBuilder str = new StringBuilder("└─");
            for (int i = 2; i < level; i++) {
                str.insert(0, "&ensp;&ensp;&ensp;&ensp;");
            }
            return str.toString();
        }
    }

}
