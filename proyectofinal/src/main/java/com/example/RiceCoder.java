package com.example;

public class RiceCoder {

    // RICE ENCODER
    public static String riceEncoder(int S, int M) {
        if (S < 0) {
            S = -S;
            // store sign as '-'
            String sign = "-";
            int K = (int) Math.ceil(Math.log(M) / Math.log(2));
            int quotient = (int) Math.floor((double) S / M);
            int remainder = S % M;
            StringBuilder q_code_str = new StringBuilder();
            for (int i = 0; i < quotient; i++) {
                q_code_str.append("1");
            }
            int diff = (int) (Math.pow(2, K) - M);
            String r_code_str;
            if (remainder < diff) {
                int b = K - 1;
                r_code_str = String.format("%" + b + "s", Integer.toBinaryString(remainder)).replace(' ', '0');
            } else {
                int b = K;
                r_code_str = String.format("%" + b + "s", Integer.toBinaryString(remainder + diff)).replace(' ', '0');
            }
            String code_word = sign + q_code_str.toString() + "0" + r_code_str;
            return code_word;
        } else {
            // positive or zero
            String sign = "+";
            int K = (int) Math.ceil(Math.log(M) / Math.log(2));
            int quotient = (int) Math.floor((double) S / M);
            int remainder = S % M;
            StringBuilder q_code_str = new StringBuilder();
            for (int i = 0; i < quotient; i++) {
                q_code_str.append("1");
            }
            int diff = (int) (Math.pow(2, K) - M);
            String r_code_str;
            if (remainder < diff) {
                int b = K - 1;
                r_code_str = String.format("%" + b + "s", Integer.toBinaryString(remainder)).replace(' ', '0');
            } else {
                int b = K;
                r_code_str = String.format("%" + b + "s", Integer.toBinaryString(remainder + diff)).replace(' ', '0');
            }
            String code_word = sign + q_code_str.toString() + "0" + r_code_str;
            return code_word;
        }
    }

    // RICE DECODER
    public static int riceDecoder(String S, int M) {
        char sign = S.charAt(0);
        String rest = S.substring(1);
        int K = (int) Math.ceil(Math.log(M) / Math.log(2));
        String[] parts = rest.split("0", 2);
        int q = parts[0].length();
        String rBits = "";
        if (parts.length > 1) {
            // get next K bits (if available)
            if (parts[1].length() >= K) {
                rBits = parts[1].substring(0, K);
            } else {
                rBits = parts[1];
            }
        }
        int r = 0;
        if (rBits.length() > 0) {
            r = Integer.parseInt(rBits, 2);
        }
        int value = q * M + r;
        if (sign == '-') {
            value = -value;
        }
        return value;
    }
}
