package com.sunlab.benchmark.workloads;

import java.util.Arrays;

public class CpuWorkLoad {

    public double[][] works(){
        var m1 = new double[100][100];
        var m2 = new double[100][100];
        for (int i = 0; i < m1.length; i++) {
            for (int j = 0; j < m1[i].length; j++) {
                m1[i][j] = i+j;
            }
        }

        for (int i = 0; i < m2.length; i++) {
            for (int j = 0; j < m2[i].length; j++) {
                m2[i][j] = i+j;
            }
        }

        //Compute 2 matrix multiply
        double[][] m3 = new double[100][100];

        for (int i = 0; i < m1.length; i++) {
            for (int j = 0; j < m2.length; j++) {
                for (int k = 0; k < m2.length; k++)
                    m3[i][j] += m1[i][k] * m2[k][j];
            }
        }
        return m3;
    }

}
