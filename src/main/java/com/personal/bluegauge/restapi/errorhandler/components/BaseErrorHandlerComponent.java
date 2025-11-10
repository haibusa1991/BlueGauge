package com.personal.bluegauge.restapi.errorhandler.components;

import com.personal.bluegauge.restapi.errorhandler.base.ErrorHandlerComponent;

public abstract class BaseErrorHandlerComponent implements ErrorHandlerComponent {

    private ErrorHandlerComponent next;

    @Override
    public void setNext(ErrorHandlerComponent next) {
        this.next = next;
    }

    @Override
    public ErrorHandlerComponent getNext() {
        return next;
    }
}
