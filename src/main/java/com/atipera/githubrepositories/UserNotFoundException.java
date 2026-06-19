package com.atipera.githubrepositories;

class UserNotFoundException extends RuntimeException {

    UserNotFoundException(String message) {
        super(message);
    }
}
