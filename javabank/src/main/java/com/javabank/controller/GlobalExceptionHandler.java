package com.javabank.controller;

import com.javabank.exception.AccountNotFoundException;
import com.javabank.exception.BankException;
import com.javabank.exception.DatabaseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

/**
 * Last line of defence: shows a friendly error page and logs details on the server only.
 * Stack traces, SQL and file paths are never sent to the browser.
 */
@ControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(AccountNotFoundException.class)
    public ModelAndView notFound(AccountNotFoundException e) {
        return page(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(DatabaseException.class)
    public ModelAndView database(DatabaseException e) {
        log.error("Database error", e);
        return page(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());   // message is already user-safe
    }

    @ExceptionHandler(BankException.class)
    public ModelAndView bank(BankException e) {
        return page(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(TypeMismatchException.class)
    public ModelAndView badInput(TypeMismatchException e) {
        return page(HttpStatus.BAD_REQUEST, "One of the values in the request was not valid.");
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView anything(Exception e) {
        if (e instanceof ErrorResponse er) {                       // 404 page, 405 method, missing parameter...
            HttpStatusCode code = er.getStatusCode();
            String msg = code.value() == 404 ? "The page you asked for does not exist."
                                             : "That request could not be processed.";
            return page(code, msg);
        }
        log.error("Unexpected error", e);
        return page(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong. Please try again.");
    }

    private ModelAndView page(HttpStatusCode status, String message) {
        ModelAndView mv = new ModelAndView("error");
        mv.setStatus(status);
        mv.addObject("status", status.value());
        mv.addObject("friendly", message);
        return mv;
    }
}
