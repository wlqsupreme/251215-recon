package org.bsq.tms.fee.integration.third.adapter.response;

import java.util.List;
import java.util.Map;

/**
 * 恒健API响应类
 * 匹配恒健API的实际响应结构
 * 
 * 
 * 
 */
public class HengjianApiResponse {
    
    private Integer statusCode;
    private Integer status;
    private Integer code;
    private String message;
    private HengjianData data;
    
    // Getters and Setters
    public Integer getStatusCode() {
        return statusCode;
    }
    
    public void setStatusCode(Integer statusCode) {
        this.statusCode = statusCode;
    }
    
    public Integer getStatus() {
        return status;
    }
    
    public void setStatus(Integer status) {
        this.status = status;
    }
    
    public Integer getCode() {
        return code;
    }
    
    public void setCode(Integer code) {
        this.code = code;
    }
    
    public String getMessage() {
        return message;
    }
    
    public void setMessage(String message) {
        this.message = message;
    }
    
    public HengjianData getData() {
        return data;
    }
    
    public void setData(HengjianData data) {
        this.data = data;
    }
    
    /**
     * 恒健API数据部分
     */
    public static class HengjianData {
        private HengjianPageable pageable;
        private Long totalElements;
        private Integer totalPages;
        private Boolean last;
        private Boolean first;
        private HengjianSort sort;
        private Integer numberOfElements;
        private Integer size;
        private Integer number;
        private List<Map<String, Object>> content;
        private Boolean empty;
        
        // Getters and Setters
        public HengjianPageable getPageable() {
            return pageable;
        }
        
        public void setPageable(HengjianPageable pageable) {
            this.pageable = pageable;
        }
        
        public Long getTotalElements() {
            return totalElements;
        }
        
        public void setTotalElements(Long totalElements) {
            this.totalElements = totalElements;
        }
        
        public Integer getTotalPages() {
            return totalPages;
        }
        
        public void setTotalPages(Integer totalPages) {
            this.totalPages = totalPages;
        }
        
        public Boolean getLast() {
            return last;
        }
        
        public void setLast(Boolean last) {
            this.last = last;
        }
        
        public Boolean getFirst() {
            return first;
        }
        
        public void setFirst(Boolean first) {
            this.first = first;
        }
        
        public HengjianSort getSort() {
            return sort;
        }
        
        public void setSort(HengjianSort sort) {
            this.sort = sort;
        }
        
        public Integer getNumberOfElements() {
            return numberOfElements;
        }
        
        public void setNumberOfElements(Integer numberOfElements) {
            this.numberOfElements = numberOfElements;
        }
        
        public Integer getSize() {
            return size;
        }
        
        public void setSize(Integer size) {
            this.size = size;
        }
        
        public Integer getNumber() {
            return number;
        }
        
        public void setNumber(Integer number) {
            this.number = number;
        }
        
        public List<Map<String, Object>> getContent() {
            return content;
        }
        
        public void setContent(List<Map<String, Object>> content) {
            this.content = content;
        }
        
        public Boolean getEmpty() {
            return empty;
        }
        
        public void setEmpty(Boolean empty) {
            this.empty = empty;
        }
    }
    
    /**
     * 恒健API分页信息
     */
    public static class HengjianPageable {
        private Integer draw;
        private Integer offset;
        private Integer pageNumber;
        private Integer pageSize;
        private Boolean paged;
        private Boolean unpaged;
        
        // Getters and Setters
        public Integer getDraw() {
            return draw;
        }
        
        public void setDraw(Integer draw) {
            this.draw = draw;
        }
        
        public Integer getOffset() {
            return offset;
        }
        
        public void setOffset(Integer offset) {
            this.offset = offset;
        }
        
        public Integer getPageNumber() {
            return pageNumber;
        }
        
        public void setPageNumber(Integer pageNumber) {
            this.pageNumber = pageNumber;
        }
        
        public Integer getPageSize() {
            return pageSize;
        }
        
        public void setPageSize(Integer pageSize) {
            this.pageSize = pageSize;
        }
        
        public Boolean getPaged() {
            return paged;
        }
        
        public void setPaged(Boolean paged) {
            this.paged = paged;
        }
        
        public Boolean getUnpaged() {
            return unpaged;
        }
        
        public void setUnpaged(Boolean unpaged) {
            this.unpaged = unpaged;
        }
    }
    
    /**
     * 恒健API排序信息
     */
    public static class HengjianSort {
        private Boolean sorted;
        private Boolean unsorted;
        private Boolean empty;
        
        // Getters and Setters
        public Boolean getSorted() {
            return sorted;
        }
        
        public void setSorted(Boolean sorted) {
            this.sorted = sorted;
        }
        
        public Boolean getUnsorted() {
            return unsorted;
        }
        
        public void setUnsorted(Boolean unsorted) {
            this.unsorted = unsorted;
        }
        
        public Boolean getEmpty() {
            return empty;
        }
        
        public void setEmpty(Boolean empty) {
            this.empty = empty;
        }
    }
} 