package com.example;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public class Main {
    public static BufferedReader br;

    public static void iniciarCliente() {
        try {
            System.out.println("Escriba la IP a conectarse (ej: localhost):");
            String ip = br.readLine();
            if (ip == null || ip.isEmpty()) ip = "localhost";
            Cliente cliente = new Cliente(ip);
            cliente.start();
            cliente.join();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        br = new BufferedReader(new InputStreamReader(System.in));
        System.out.println("¿Desea ser servidor? (s/n)");
        try {
            String resp = br.readLine();
            if (resp != null && resp.toLowerCase().startsWith("s")) {
                Servidor servidor = new Servidor();
                servidor.start();
                servidor.join();
            } else {
                iniciarCliente();
            }
        } catch (Exception e) {
            System.out.println("Problema al leer desde el teclado");
            e.printStackTrace();
        }
    }
}