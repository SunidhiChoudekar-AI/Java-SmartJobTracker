package com.jobtracker.util;

import java.util.Random;

public class OtpUtil {

    private static final Random random = new Random();

    public static String generateOTP() {
        int otp = 100000 + random.nextInt(900000); // Generates 6-digit number
        return String.valueOf(otp);
    }
}