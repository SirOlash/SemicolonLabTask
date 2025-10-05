package com.Semicolon.exceptions.api;

import com.Semicolon.api.FieldDetail;
import org.springframework.http.HttpStatus;

public class UserNotFoundException extends ApiException {
    public UserNotFoundException () {
        super("INVALID_iD",
                "No user found with that id",
                HttpStatus.NOT_FOUND,
                new FieldDetail("User", "Invalid id"));
    }
}
