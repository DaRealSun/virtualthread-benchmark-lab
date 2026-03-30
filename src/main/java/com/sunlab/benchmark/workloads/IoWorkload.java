package com.sunlab.benchmark.workloads;

import java.util.Random;

public class IoWorkload {
    public String works(){
        try {
            Random r = new Random();

            Thread.sleep(r.nextInt(151)+50);
            return "Work";
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }
}
