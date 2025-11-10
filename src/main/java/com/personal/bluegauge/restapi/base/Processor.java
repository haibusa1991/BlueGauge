package com.personal.bluegauge.restapi.base;


public interface Processor<O extends ProcessorOutput, I extends ProcessorInput> {
    O execute(I input);
}
