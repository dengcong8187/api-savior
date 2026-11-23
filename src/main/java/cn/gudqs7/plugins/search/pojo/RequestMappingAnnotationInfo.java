package cn.gudqs7.plugins.search.pojo;

import lombok.Data;

import java.util.List;

/**
 * RequestMapping 注解信息类
 *
 * @author wq
 * @date 2022/6/10
 */
@Data
public class RequestMappingAnnotationInfo {

    private List<String> value;
    private List<String> path;
    private List<String> params;
    private List<String> method;

    public List<String> getValueOrPath() {
        if (this.value != null && !this.value.isEmpty()) {
            return this.value;
        }
        if (this.path != null && !this.path.isEmpty()) {
            return this.path;
        }
        return List.of("/");
    }

}
