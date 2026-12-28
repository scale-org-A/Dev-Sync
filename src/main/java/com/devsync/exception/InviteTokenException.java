package com.devsync.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InviteTokenException extends RuntimeException {
    public InviteTokenException(String message) {
        super(message);
    }
}
