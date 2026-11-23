package cn.gudqs7.plugins.common.resolver.comment;

import cn.gudqs7.plugins.common.consts.CommonConst;
import cn.gudqs7.plugins.common.enums.CommentTagEnum;
import cn.gudqs7.plugins.common.enums.MoreCommentTagEnum;
import cn.gudqs7.plugins.common.pojo.resolver.CommentInfo;
import cn.gudqs7.plugins.common.pojo.resolver.CommentInfoTag;
import com.intellij.psi.PsiAnnotation;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiMethod;
import com.intellij.psi.PsiParameter;
import com.intellij.psi.javadoc.PsiDocComment;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author wq
 */
public class PsiParameterAnnotationHolderImpl extends AbstractFieldAnnotationHolder {

    private final PsiParameter psiParameter;

    public PsiParameterAnnotationHolderImpl(PsiParameter psiParameter) {
        this.psiParameter = psiParameter;
    }

    @Override
    public PsiAnnotation getAnnotationByQname(String qName) {
        return psiParameter.getAnnotation(qName);
    }

    @Override
    public CommentInfoTag getCommentInfoByComment() {
        CommentInfoTag commentInfoTag = new CommentInfoTag();
        PsiElement parent = psiParameter.getParent().getParent();
        String parameterName = psiParameter.getName();

        if (parent instanceof PsiMethod) {
            for (PsiElement child : parent.getChildren()) {
                if (child instanceof PsiDocComment) {
                    Map<String, CommentTagEnum> commentTagMap = CommentTagEnum.allTagMap();
                    Map<String, MoreCommentTagEnum> moreCommentTagMap = MoreCommentTagEnum.allTagMap();
                    PsiDocComment psiComment = (PsiDocComment) child;
                    String text = psiComment.getText();

                    if (text.startsWith("/**") && text.endsWith("*/")) {
                        String[] lines = text.replaceAll("\r", "").split("\n");
                        for (String line : lines) {
                            // 注释的开始和结束标记不需要处理
                            if (line.contains("/**") || line.contains("*/")) {
                                continue;
                            }
                            line = processCommentLine(line);
                            if (line == null) {
                                continue;
                            }
                            if (line.startsWith("@param")) {
                                processParamTag(line, parameterName, commentTagMap, moreCommentTagMap, commentInfoTag);
                            }
                        }
                    }
                    break;
                }
            }
        }

        dealOtherAnnotation(commentInfoTag);
        return commentInfoTag;
    }

    private String processCommentLine(String line) {
        // 去除注释前缀并修剪空白字符
        line = removeJavaDocPrefix(line).trim();
        if (StringUtils.isBlank(line)) {
            return null; // 如果行为空或仅包含空白字符，返回 null
        }
        return line;
    }

    private void processParamTag(String line, String parameterName,
                                 Map<String, CommentTagEnum> commentTagMap,
                                 Map<String, MoreCommentTagEnum> moreCommentTagMap,
                                 CommentInfoTag commentInfoTag) {
        // 去掉 "@param" 前缀并修剪
        line = line.substring("@param".length()).trim();

        // 分割参数名和注释内容
        String[] paramInfoArray = line.split(" ", 2);
        if (paramInfoArray.length < 2) {
            return; // 格式错误，跳过
        }

        String fieldName = paramInfoArray[0];
        if (!fieldName.equals(parameterName)) {
            return; // 不是当前参数，跳过
        }

        // 获取注释内容并清理前后空格
        String tagContent = paramInfoArray[1].trim();

        // 安全拆分：支持多个空格、Tab 等空白符; 行内 tag 内部的空格需保留
        List<String> tagEntryList = splitCommentEntry(tagContent);

        for (String tagEntry : tagEntryList) {
            boolean fromInlineTag = tagEntry.startsWith("{@");
            tagEntry = cleanJavaDocText(tagEntry);
            if (StringUtils.isBlank(tagEntry)) {
                continue;
            }
            if (fromInlineTag) {
                // 行内 tag 的内容是正文, 即使与 tag 同名也不能当 tag 处理
                commentInfoTag.appendValue(tagEntry, CommonConst.SPACE);
                continue;
            }
            String tagName = tagEntry;
            String tagVal = null;

            if (tagEntry.contains("=")) {
                String[] tagKeyValue = tagEntry.split("=", 2);
                tagName = tagKeyValue[0];
                if (tagKeyValue.length > 1) {
                    tagVal = tagKeyValue[1];
                }
            }

            if (commentTagMap.containsKey(tagName)) {
                setCommentInfoByTag(commentInfoTag, tagName, tagVal);
            } else if (moreCommentTagMap.containsKey(tagName)) {
                commentInfoTag.appendToTag(tagName, tagVal);
            } else {
                commentInfoTag.appendValue(tagEntry, CommonConst.SPACE);
            }
        }
    }

    /**
     * 按空白拆分成条目, 行内 tag(如 {@code submit = true})整体算一个条目
     *
     * @param content 注释内容
     * @return 条目列表
     */
    private List<String> splitCommentEntry(String content) {
        List<String> entryList = new ArrayList<>();
        StringBuilder inlineTag = null;
        for (String entry : content.trim().split("\\s+")) {
            if (inlineTag != null) {
                inlineTag.append(" ").append(entry);
                if (entry.endsWith("}")) {
                    entryList.add(inlineTag.toString());
                    inlineTag = null;
                }
            } else if (entry.startsWith("{@") && !entry.endsWith("}")) {
                inlineTag = new StringBuilder(entry);
            } else {
                entryList.add(entry);
            }
        }
        if (inlineTag != null) {
            entryList.add(inlineTag.toString());
        }
        return entryList;
    }


    @Override
    public CommentInfo getCommentInfoByAnnotation() {
        CommentInfo commentInfo = new CommentInfo();
        boolean hasParamAnnotatation = hasAnnotation(QNAME_OF_PARAM);
        if (hasParamAnnotatation) {
            commentInfo.setHidden(getAnnotationValueByParam(CommentTagEnum.HIDDEN.getTag()));
            commentInfo.setRequired(getAnnotationValueByParam(CommentTagEnum.REQUIRED.getTag()));
            commentInfo.setValue(getAnnotationValueByParam(CommentTagEnum.DEFAULT.getTag()));
            commentInfo.setExample(getAnnotationValueByParam(CommentTagEnum.EXAMPLE.getTag()));
        }
        dealOtherAnnotation(commentInfo);
        return commentInfo;
    }


    private void dealOtherAnnotation(CommentInfo commentInfo) {
        boolean hasReqParamAnnotation = hasAnnotation(QNAME_OF_REQ_PARAM);
        if (hasReqParamAnnotation) {
            String name = getAnnotationValueByReqParam("name");
            if (name == null) {
                name = getAnnotationValueByReqParam(CommentTagEnum.DEFAULT.getTag());
            }
            commentInfo.setName(name);
            Boolean required = getAnnotationValueByReqParam(CommentTagEnum.REQUIRED.getTag());
            if (required == null || required) {
                commentInfo.setRequired(true);
            }
        }
        // 处理日期注解
        handleDateFormatAnnotation(commentInfo);
        // 根据 @Valid 配置信息覆盖是否必填字段
        overrideRequiredByValid(commentInfo);
        // 往更多说明填充一些信息
        addInfoToNotes(commentInfo);
    }

    /**
     * 获取注解中的信息
     *
     * @param attr 注解字段
     * @return 信息
     */
    private <T> T getAnnotationValueByReqParam(String attr) {
        return getAnnotationValueByQname(QNAME_OF_REQ_PARAM, attr);
    }

    /**
     * 获取注解中的信息
     *
     * @param attr 注解字段
     * @return 信息
     */
    protected <T> T getAnnotationValueByParam(String attr) {
        return getAnnotationValueByQname(QNAME_OF_PARAM, attr);
    }


    @Override
    protected boolean usingAnnotation() {
        return hasAnyOneAnnotation(QNAME_OF_PARAM);
    }
}
