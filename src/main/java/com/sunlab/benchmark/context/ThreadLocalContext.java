package com.sunlab.benchmark.context;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ThreadLocalContext {
    //ThreadLocal
    private static final ThreadLocal<String> REQUEST_ID = new ThreadLocal<>();
    ExecutorService es = Executors.newVirtualThreadPerTaskExecutor();
    List<Future<String>> futures=new ArrayList<>();

    //InheritableThreadLocal
    private static final InheritableThreadLocal<String> REQUEST_IDD = new InheritableThreadLocal<>();
    List<Future<String>> futuresInheritable=new ArrayList<>();

    public static void main(String[] args) throws ExecutionException, InterruptedException {
        ThreadLocalContext threadLocal = new ThreadLocalContext();

        System.out.println("=== Plain ThreadLocal ===");
        threadLocal.handleRequest("REQ-12345");
        for(Future<String> future: threadLocal.futures){
            IO.println(future.get());
        }


        System.out.println("=== InheritableThreadLocal ===");
        threadLocal.handleRequestInheritable("REQ-12345");
        for(Future<String> future: threadLocal.futuresInheritable){
            IO.println(future.get());
        }
    }

    void handleRequest(String requestId) {
        REQUEST_ID.set(requestId);       // store on this thread
        futures.add(es.submit(()->{return Thread.currentThread() + " sees:" + REQUEST_ID.get();}));
        futures.add(es.submit(()->{return Thread.currentThread() + " sees:" + REQUEST_ID.get();}));
        futures.add(es.submit(()->{return Thread.currentThread() + " sees:" + REQUEST_ID.get();}));
        REQUEST_ID.remove();             // cleanup
    }


    void handleRequestInheritable(String requestId){
        REQUEST_IDD.set(requestId);       // store on this thread
        futuresInheritable.add(es.submit(()->{return Thread.currentThread() + " sees:" + REQUEST_IDD.get();}));
        futuresInheritable.add(es.submit(()->{return Thread.currentThread() + " sees:" + REQUEST_IDD.get();}));
        futuresInheritable.add(es.submit(()->{return Thread.currentThread() + " sees:" + REQUEST_IDD.get();}));
        REQUEST_IDD.remove();             // cleanup
    }

}
