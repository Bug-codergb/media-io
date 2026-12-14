package com.fileioserver.common.result;

import lombok.Data;

@Data
public class Result<T> {
    private Integer code;
    private String msg;
    private T data;

    public static <T> Result<T> success(T data, String msg, Integer code) {
        Result<T> r = new Result<>();
        String message = msg == null ? "success" : msg;
        Integer resCode = code == null ? 200 : code;
        r.setCode(resCode);
        r.setMsg(message);
        r.setData(data);

        return r;
    }
}