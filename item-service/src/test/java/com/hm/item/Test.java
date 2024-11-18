package com.hm.item;

import org.springframework.boot.test.context.SpringBootTest;

import java.util.Arrays;

@SpringBootTest
public class Test {
    @org.junit.Test
    public void dp(){
        int[] coins = new int[3];
        coins[0]=1;
        coins[1]=2;
        coins[2]=5;
        int amount =5;

//        int[][] result = new int[4][6];
//        for (int i = 0; i<=3 ;i++){
//            for (int j = 0;j<=amount;j++){
//                if (j==0){
//                    result[i][j]=1;
//                }
//                else if (i==0){
//                    result[i][j]=0;
//                }else {
//                    result[i][j] = result[i - 1][j];
//                    if(j >= coins[i-1]){
//                        result[i][j] += result[i][j-coins[i-1]];
//                    }
//                }
//            }
//        }

        int[] result =new int[6];
        Arrays.fill(result,5);
        result[0]=0;
//        for(int i=0;i<1;i++){
//            for (int j=coins[i];j<=amount;j++){
//                result[j] = result[j] + result[j-coins[i]];
//            }
//        }

        for (int i=0 ;i<3; i++){
            for (int j=coins[i];j<=amount;j++){
                result[j] = Math.min(result[j], (result[j-coins[i]]+1) );

            }
        }
        System.out.println(result[5]);
        System.out.println(Arrays.toString(result));
//        System.out.println(result[3][5]);
//        System.out.println(Arrays.deepToString(result));

    }

    @org.junit.Test
    public void bag01(){

        int[] good = new int[]{1, 3, 5};
        int[] value = new int[]{1,4,6};
        int bag = 10;

        int[] res = new int[11];
        Arrays.fill(res,0);

        for (int i=0;i<good.length;i++){
            for (int j=bag;j>=good[i];j--){
                res[j] = Math.max(res[j],res[j-good[i]]+value[i]);
            }
        }
        System.out.println(res[10]);
        System.out.println(Arrays.toString(res));

    }
}
