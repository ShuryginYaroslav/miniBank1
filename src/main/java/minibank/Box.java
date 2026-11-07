package minibank;

import bank.domain.*;
import bank.application.*;
import bank.ports.*;
import bank.adapters.*;

public class Box<T> {
    private T value;

    public void set(T value) {
        this.value = value;
    }

    public T get() {
        return value;
    }
}
