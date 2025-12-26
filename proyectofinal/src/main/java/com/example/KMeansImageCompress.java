package com.example;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Random;
import java.util.Scanner;

import javax.imageio.ImageIO;

public class KMeansImageCompress {

    public static double[][] readImage(String path) throws IOException {
        BufferedImage img = ImageIO.read(new File(path));
        int w = img.getWidth();
        int h = img.getHeight();
        double[][] points = new double[w * h][3];
        int idx = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = img.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                points[idx][0] = r / 255.0;
                points[idx][1] = g / 255.0;
                points[idx][2] = b / 255.0;
                idx++;
            }
        }
        return points;
    }

    public static Object[] initializeMeans(double[][] points, int clusters) {
        int m = points.length;
        int n = points[0].length;
        double[][] means = new double[clusters][n];
        Random rnd = new Random();
        for (int i = 0; i < clusters; i++) {
            // random nomas
            int rand1 = rnd.nextInt(m);
            int rand2 = rnd.nextInt(m);
            means[i][0] = points[rand1][0];
            means[i][1] = points[rand2][1];
            means[i][2] = points[rand2][2];
        }
        return new Object[]{points, means};
    }

    public static double distance2D(double x1, double y1, double x2, double y2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        return Math.sqrt(dx * dx + dy * dy);
    }

    public static Object[] kMeans(double[][] points, double[][] means, int clusters) {
        int iterations = 10;
        int m = points.length;
        int[] index = new int[m];
        while (iterations > 0) {
            for (int j = 0; j < m; j++) {
                double minv = Double.MAX_VALUE;
                int temp = -1;
                for (int k = 0; k < clusters; k++) {
                    double x1 = points[j][0];
                    double y1 = points[j][1];
                    double x2 = means[k][0];
                    double y2 = means[k][1];
                    double dist = distance2D(x1, y1, x2, y2);
                    if (dist < minv) {
                        minv = dist;
                        temp = k;
                    }
                }
                index[j] = temp;
            }
            for (int k = 0; k < clusters; k++) {
                double sumx = 0.0;
                double sumy = 0.0;
                int count = 0;
                for (int j = 0; j < m; j++) {
                    if (index[j] == k) {
                        sumx += points[j][0];
                        sumy += points[j][1];
                        count++;
                    }
                }
                if (count == 0) count = 1; // por si
                means[k][0] = sumx / count;
                means[k][1] = sumy / count;
            }
            iterations--;
        }
        return new Object[]{means, index};
    }

    public static void compressImage(double[][] means, int[] index, double[][] points, int width, int height, int clusters) throws IOException {
        double[][] recovered = new double[points.length][3];
        for (int i = 0; i < points.length; i++) {
            int k = index[i];
            recovered[i][0] = means[k][0];
            recovered[i][1] = means[k][1];
            recovered[i][2] = means[k][2]; // azul ni se tocó xd
        }
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        int idx = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int r = (int) Math.round(clamp(recovered[idx][0]) * 255.0);
                int g = (int) Math.round(clamp(recovered[idx][1]) * 255.0);
                int b = (int) Math.round(clamp(recovered[idx][2]) * 255.0);
                int rgb = (r << 16) | (g << 8) | b;
                out.setRGB(x, y, rgb);
                idx++;
            }
        }
        File outFile = new File("compressed_" + clusters + "_colors.png");
        ImageIO.write(out, "png", outFile);
        System.out.println("listo: " + outFile.getAbsolutePath());
    }

    private static double clamp(double v) {
        if (Double.isNaN(v)) return 0.0;
        if (v < 0.0) return 0.0;
        if (v > 1.0) return 1.0;
        return v;
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        try {
            String inputPath = "C:/Users/Venus/Downloads/Input_pic.PNG";

            BufferedImage tmp = ImageIO.read(new File(inputPath));
            int width = tmp.getWidth();
            int height = tmp.getHeight();
            double[][] points = readImage(inputPath);
            System.out.print("Enter colors (default 16): ");
            String line = sc.nextLine().trim();
            int clusters;
            if (line.isEmpty()) clusters = 16;
            else {
                try {
                    clusters = Integer.parseInt(line);
                } catch (NumberFormatException e) {
                    clusters = 16;
                }
            }
            Object[] init = initializeMeans(points, clusters);
            double[][] means = (double[][]) init[1];
            Object[] res = kMeans(points, means, clusters);
            double[][] finalMeans = (double[][]) res[0];
            int[] index = (int[]) res[1];
            compressImage(finalMeans, index, points, width, height, clusters);
        } catch (IOException e) {
            System.err.println("rip imagen: " + e.getMessage());
            e.printStackTrace();
        } finally {
            sc.close();
        }
    }
}
