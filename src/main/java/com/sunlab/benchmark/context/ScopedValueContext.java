package com.sunlab.benchmark.context;

import java.util.concurrent.StructuredTaskScope;

public class ScopedValueContext {
    private static final ScopedValue<String> REQUEST_ID = ScopedValue.newInstance();

    public static void main(String[] args) {
        ScopedValue.where(REQUEST_ID,"REQ-12345").run(()->{

            try(var scope = StructuredTaskScope.open()){

                StructuredTaskScope.Subtask<String> log1 = scope.fork(()->REQUEST_ID.get());
                StructuredTaskScope.Subtask<String> log2 = scope.fork(()->REQUEST_ID.get());
                StructuredTaskScope.Subtask<String> log3 = scope.fork(()->REQUEST_ID.get());
                StructuredTaskScope.Subtask<String> logInner = scope.fork(()-> {
                    String original = REQUEST_ID.get();
                    //Rebind in a nested scope
                    ScopedValue.where(REQUEST_ID,"REQ-NESTED").run(()->{
                        IO.println("Nested scope sees: "+ REQUEST_ID.get());
                    });
                    //After Nested scope ends, original binding is restored
                    IO.println("Back to original "+ REQUEST_ID.get());
                    return original;
                });


                scope.join();
                IO.println(logInner.get());
                IO.println(log1.get());
                IO.println(log2.get());
                IO.println(log3.get());


            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }


        });

    }
}