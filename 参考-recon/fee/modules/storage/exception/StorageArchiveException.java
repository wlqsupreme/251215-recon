package org.bsq.tms.fee.modules.storage.exception;

/**
 * 归档批次处理异常，保证单批次失败能够被上层感知。
 *
 * @author linyinghao
 */
public class StorageArchiveException extends RuntimeException {

    public StorageArchiveException(String message) {
        super(message);
    }

    public StorageArchiveException(String message, Throwable cause) {
        super(message, cause);
    }
}

