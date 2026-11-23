package cn.gudqs7.plugins.common.resolver.comment;

import cn.gudqs7.plugins.common.consts.CommonConst;
import cn.gudqs7.plugins.common.enums.MoreCommentTagEnum;
import cn.gudqs7.plugins.common.pojo.resolver.CommentInfo;
import cn.gudqs7.plugins.common.pojo.resolver.CommentInfoTag;
import cn.gudqs7.plugins.common.util.structure.BaseTypeParseUtil;
import cn.gudqs7.plugins.common.util.structure.PsiAnnotationUtil;
import com.intellij.psi.PsiAnnotation;
import org.apache.commons.lang3.StringUtils;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 注解/注释获取-基类
 *
 * @author wenquan
 * @date 2022/5/27
 */
public abstract class AbstractAnnotationHolder implements AnnotationHolder {

    /**
     * javadoc 行内 tag, 如 {@code xxx}、{@link com.foo.Bar}、{@literal <T>}
     */
    private static final Pattern JAVA_DOC_INLINE_TAG = Pattern.compile("\\{@(code|literal|value|link|linkplain)\\s*([^{}]*)}");

    /**
     * 行内 tag 中的包名前缀, 如 {@link com.foo.Bar} 中的 com.foo.
     */
    private static final Pattern JAVA_DOC_LEADING_PACKAGE = Pattern.compile("^(?:[A-Za-z_$][\\w$]*\\.)+");

    /**
     * javadoc 段落标记, 文档本身按行分段, 故转成空格避免两段文字粘连
     */
    private static final Pattern JAVA_DOC_PARAGRAPH_TAG = Pattern.compile("(?i)</?p\\s*/?>");

    /**
     * 连续空白, 用于合并移除段落标记后多出来的空格
     */
    private static final Pattern MULTI_BLANK = Pattern.compile("[ \\t]{2,}");

    /**
     * Markdown 行内代码标记, javadoc 的 code / literal 用它包起来才能渲染成代码
     */
    private static final String JAVA_DOC_CODE_WRAP = "`";

    @Override
    public CommentInfo getCommentInfo() {
        CommentInfo commentInfo;
        CommentInfoTag commentInfoByComment = getCommentInfoByComment();
        if (usingAnnotation()) {
            if (commentInfoByComment.isImportant()) {
                commentInfo = commentInfoByComment;
            } else {
                commentInfo = getCommentInfoByAnnotation();
                // 即使使用注解, 附加注释也会生效
                commentInfo.setOtherTagMap(commentInfoByComment.getOtherTagMap());
            }
        } else {
            commentInfo = commentInfoByComment;
        }
        commentInfo.setParent(this);
        return commentInfo;
    }

    @Override
    public boolean hasAnnotation(String qName) {
        return getAnnotationByQname(qName) != null;
    }

    @Override
    public boolean hasAnyOneAnnotation(String... qNames) {
        for (String qName : qNames) {
            boolean hasAnnotation = getAnnotationByQname(qName) != null;
            if (hasAnnotation) {
                return true;
            }
        }
        return false;
    }

    /**
     * 使用注解还是注释信息为主
     *
     * @return true: 注解信息 false: 注释信息
     */
    protected abstract boolean usingAnnotation();

    /**
     * 获取注解中的信息
     *
     * @param qname 指定注解
     * @param attr  注解字段
     * @return 信息
     */
    protected <T> T getAnnotationValueByQname(String qname, String attr) {
        PsiAnnotation psiAnnotation = getAnnotationByQname(qname);
        return PsiAnnotationUtil.getAnnotationValue(psiAnnotation, attr, null);
    }

    /**
     * 获取注解中的信息(返回列表)
     *
     * @param qname 指定注解
     * @param attr  注解字段
     * @return 信息
     */
    protected <T> List<T> getAnnotationListValueByQname(String qname, String attr) {
        PsiAnnotation psiAnnotation = getAnnotationByQname(qname);
        return PsiAnnotationUtil.getAnnotationListValue(psiAnnotation, attr, null);
    }

    /**
     * 获取 bool 字符串的值, 不指定 false 则认为是 true
     *
     * @param tagVal bool 字符串
     * @return bool 值
     */
    protected boolean getBooleanVal(String tagVal) {
        boolean flag;
        if (StringUtils.isBlank(tagVal)) {
            flag = true;
        } else {
            flag = BaseTypeParseUtil.parseBoolean(tagVal, true);
        }
        return flag;
    }

    /**
     * 字段/参数增加更多信息
     *
     * @param commentInfo 原始数据
     */
    protected void addInfoToNotes(CommentInfo commentInfo) {
        String notes = commentInfo.getNotes("");
        if (StringUtils.isNotBlank(notes)) {
            notes += CommonConst.BREAK_LINE;
        }
        String example = commentInfo.getExample("");
        if (StringUtils.isNotBlank(example)) {
            notes += "示例值为 " + example + CommonConst.BREAK_LINE;
        }
        boolean hasLengthAnnotation = hasAnnotation(QNAME_OF_VALID_LENGTH_HIBERNATE);
        if (hasLengthAnnotation) {
            Integer min = getAnnotationValueByQname(QNAME_OF_VALID_LENGTH_HIBERNATE, "min");
            Integer max = getAnnotationValueByQname(QNAME_OF_VALID_LENGTH_HIBERNATE, "max");
            if (min != null) {
                notes += "最小长度为 " + min + CommonConst.BREAK_LINE;
            }
            if (max != null) {
                notes += "最大长度为 " + max + CommonConst.BREAK_LINE;
            }
        }
        Number min = null;
        Number max = null;
        if (hasAnnotation(QNAME_OF_VALID_RANGE_HIBERNATE)) {
            min = getAnnotationValueByQname(QNAME_OF_VALID_RANGE_HIBERNATE, "min");
            max = getAnnotationValueByQname(QNAME_OF_VALID_RANGE_HIBERNATE, "max");
        }
        if (hasAnnotation(QNAME_OF_VALID_MIN_JAVAX)) {
            min = getAnnotationValueByQname(QNAME_OF_VALID_MIN_JAVAX, "value");
        }
        if (hasAnnotation(QNAME_OF_VALID_MAX_JAVAX)) {
            max = getAnnotationValueByQname(QNAME_OF_VALID_MAX_JAVAX, "value");
        }
        if (hasAnnotation(QNAME_OF_VALID_MIN_JAKARTA)) {
            min = getAnnotationValueByQname(QNAME_OF_VALID_MIN_JAKARTA, "value");
        }
        if (hasAnnotation(QNAME_OF_VALID_MAX_JAKARTA)) {
            max = getAnnotationValueByQname(QNAME_OF_VALID_MAX_JAKARTA, "value");
        }
        if (min != null) {
            notes += "最小值为 " + min + CommonConst.BREAK_LINE;
        }
        if (max != null) {
            notes += "最大值为 " + max + CommonConst.BREAK_LINE;
        }
        if (notes.endsWith(CommonConst.BREAK_LINE)) {
            notes = notes.substring(0, notes.length() - CommonConst.BREAK_LINE.length());
        }
        commentInfo.setNotes(notes);
    }

    /**
     * 根据 @Valid 相关注解覆盖是否必填信息
     *
     * @param commentInfo 原始信息
     */
    protected void overrideRequiredByValid(CommentInfo commentInfo) {
        boolean hasRequiredAnnotation = hasAnyOneAnnotation(
                QNAME_OF_VALID_NOT_NULL_JAVAX,
                QNAME_OF_VALID_NOT_EMPTY_JAVAX,
                QNAME_OF_VALID_NOT_BLANK_JAVAX,
                QNAME_OF_VALID_NOT_NULL_JAKARTA,
                QNAME_OF_VALID_NOT_EMPTY_JAKARTA,
                QNAME_OF_VALID_NOT_BLANK_JAKARTA,
                QNAME_OF_VALID_NOT_NULL_HIBERNATE,
                QNAME_OF_VALID_NOT_EMPTY_HIBERNATE,
                QNAME_OF_VALID_NOT_BLANK_HIBERNATE
                );
        if (hasRequiredAnnotation) {
            commentInfo.setRequired(true);
        }
    }

    /**
     * 处理日期注解
     *
     * @param commentInfo 原始信息
     */
    protected void handleDateFormatAnnotation(CommentInfo commentInfo) {
        boolean hasJsonFormatAnnotation = hasAnnotation(QNAME_OF_JSON_FORMAT);
        if (hasJsonFormatAnnotation) {
            String pattern = getAnnotationValueByQname(QNAME_OF_JSON_FORMAT, "pattern");
            if (StringUtils.isNotBlank(pattern)) {
                commentInfo.appendToTag(MoreCommentTagEnum.JSON_FORMAT.getTag(), pattern);
            }
        }
        boolean hasDateFormatAnnotation = hasAnnotation(QNAME_OF_DATE_TIME_FORMAT);
        if (hasDateFormatAnnotation) {
            String pattern = getAnnotationValueByQname(QNAME_OF_DATE_TIME_FORMAT, "pattern");
            if (StringUtils.isNotBlank(pattern)) {
                commentInfo.appendToTag(MoreCommentTagEnum.DATE_FORMAT.getTag(), pattern);
            }
        }
    }

    protected String removeJavaDocPrefix(String line) {
        return line.replaceFirst("\\*", "").trim();
    }

    /**
     * 是否为 tag 行, 只有行首的 @/# 才表示 tag;
     * 行内的 {@code xxx} 是 javadoc 行内 tag, 属于正文, 不能当 tag 处理
     *
     * @param line 已去掉注释前缀的单行文本
     * @return true: tag 行 false: 正文行
     */
    protected boolean isJavaDocTagLine(String line) {
        return line.startsWith("@") || line.startsWith("#");
    }

    /**
     * 清理正文中的 javadoc 语法, 转成 Markdown 文本
     * <p>
     * {@code xxx} / {@literal xxx} 转成行内代码; {@link Xxx} / {@linkplain Xxx} 保留链接文字或去包名的类名;
     * 段落标记 &lt;p&gt; 因文档以换行分段, 转成空格
     * <p>
     * Postman / Amp / OneApi / 示例值等非 Markdown 场景请用 StringTool.removeMd 去掉行内代码标记
     *
     * @param text 正文
     * @return 清理后的正文
     */
    protected String cleanJavaDocText(String text) {
        if (StringUtils.isBlank(text)) {
            return text;
        }
        Matcher matcher = JAVA_DOC_INLINE_TAG.matcher(text);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String inlineTagVal = resolveJavaDocInlineTag(matcher.group(1), matcher.group(2));
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(inlineTagVal));
        }
        matcher.appendTail(buffer);
        String result = JAVA_DOC_PARAGRAPH_TAG.matcher(buffer.toString()).replaceAll(" ");
        return MULTI_BLANK.matcher(result).replaceAll(" ").trim();
    }

    private String resolveJavaDocInlineTag(String tagName, String tagContent) {
        String content = tagContent.trim();
        if ("link".equals(tagName) || "linkplain".equals(tagName)) {
            // {@link 类#成员 展示文字}: 优先取展示文字
            int indexOfSpace = content.indexOf(' ');
            if (indexOfSpace > 0) {
                return content.substring(indexOfSpace + 1).trim();
            }
            return JAVA_DOC_LEADING_PACKAGE.matcher(content).replaceFirst("");
        }
        if ("value".equals(tagName)) {
            return content;
        }
        return JAVA_DOC_CODE_WRAP + content + JAVA_DOC_CODE_WRAP;
    }

}
