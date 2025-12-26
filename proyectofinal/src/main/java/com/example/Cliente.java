package com.example;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.IOException; // Necesario para reproducir audio
import java.net.Socket;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

public class Cliente extends Thread {
    protected int port = 12345;
    public String serverName;

    public Cliente(String host) {
        this.serverName = host;
    }

    @Override
    public void run() {
        Scanner scan = new Scanner(System.in);
        boolean flag = true;
        while (flag){
        try {
            System.out.println("Conectandose a " + serverName + " en el puerto " + port);
            Socket client = new Socket(serverName, port);
            System.out.println("Conectado con éxito.");

            DataOutputStream out = new DataOutputStream(client.getOutputStream());
            DataInputStream in = new DataInputStream(client.getInputStream());

            // --- MENÚ ---
            System.out.println("\n--- TIPO DE COMPRESION ---");
            System.out.println("1. Huffman (Texto)");
            System.out.println("2. KMeans (Imagen)");
            System.out.println("3. Rice (Audio .wav / Otros)");
            System.out.println("4. Exit");
            System.out.print("Elige opcion: ");
            
            int opcion = -1;
            try {
                opcion = Integer.parseInt(scan.nextLine());
            } catch (NumberFormatException e) {
                System.out.println("Opción inválida.");
            }

            System.out.print("Ingrese la ruta absoluta del archivo a enviar: ");
            String path = scan.nextLine();
            File file = new File(path);

            if (!file.exists()) {
                System.out.println("El archivo no existe.");
                client.close();
                return;
            }

            String fileName = file.getName();

            switch (opcion) {
                case 1: // HUFFMAN
                    System.out.println("Iniciando compresión Huffman...");
                    
                    // 1. Comprimir localmente
                    HuffmanCoding h = new HuffmanCoding(path);
                    String huffmanPath = h.compress(); 
                    
                    // 2. Avisar al servidor (Metadatos)
                    out.writeUTF("HUFFMAN|" + fileName);

                    // 3. ENVIAR DICCIONARIO DE FRECUENCIAS
                    // (Vital para que el servidor pueda reconstruir el árbol y no se cuelgue)
                    Map<Character, Integer> freqs = getFrequencies(path);
                    out.writeUTF("FREQ_START"); 
                    out.writeInt(freqs.size());
                    for (Map.Entry<Character, Integer> e : freqs.entrySet()) {
                        out.writeChar(e.getKey());
                        out.writeInt(e.getValue());
                    }

                    // 4. Enviar el archivo comprimido (.bin) en Base64
                    enviarArchivoBase64(new File(huffmanPath), out);
                    break;

                case 2: // KMEANS
                    System.out.println("--- Configuración KMeans ---");
                    System.out.print("Ingrese el número de colores (clusters) [Default 16]: ");
                    String inputClusters = scan.nextLine();
                    
                    int clusters = 16; // Valor por defecto
                    try {
                        if (!inputClusters.trim().isEmpty()) {
                            clusters = Integer.parseInt(inputClusters);
                        }
                    } catch (NumberFormatException e) {
                        System.out.println("Número no válido. Se usará 16.");
                    }

                    System.out.println("Procesando imagen con " + clusters + " colores... (Esto puede tardar un poco)");
                    
                    out.writeUTF("KMEANS|" + fileName);
                    
                    // Lógica KMeans
                    double[][] points = KMeansImageCompress.readImage(path);
                    Object[] init = KMeansImageCompress.initializeMeans(points, clusters);
                    double[][] means = (double[][]) init[1];
                    Object[] res = KMeansImageCompress.kMeans(points, means, clusters);
                    double[][] finalMeans = (double[][]) res[0];
                    int[] index = (int[]) res[1];
                    
                    // Guardar imagen comprimida localmente
                    java.awt.image.BufferedImage tmp = javax.imageio.ImageIO.read(file);
                    KMeansImageCompress.compressImage(finalMeans, index, points, tmp.getWidth(), tmp.getHeight(), clusters);
                    
                    // Archivo resultante
                    File kFile = new File("compressed_" + clusters + "_colors.png");
                    
                    enviarArchivoBase64(kFile, out);
                    break;

                case 3: // RICE
                    System.out.println("Opción Rice seleccionada.");
                    
                    // --- REPRODUCIR ANTES DE ENVIAR ---
                    reproducirAudio(path);
                    // ----------------------------------

                    System.out.println("Codificando y enviando...");
                    out.writeUTF("RICE|" + fileName);
                    
                    FileInputStream fis = new FileInputStream(file);
                    int b;
                    int M = 8; // Parámetro Rice
                    while ((b = fis.read()) != -1) {
                        // Enviamos la cadena de bits directa
                        out.writeUTF(RiceCoder.riceEncoder(b, M));
                    }
                    fis.close();
                    out.writeUTF("END");
                    break;

                case 4:
                    System.out.println("Cerrando servidor");
                     client.close();
                     flag = false;

                default:
                    System.out.println("Opción no válida.");
                    client.close();
                    return;
                
            }

            System.out.println("Datos enviados. Esperando confirmación del servidor...");
            System.out.println("Servidor dice: " + in.readUTF());

           
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    }

    // --- MÉTODOS AUXILIARES ---

    // Envía cualquier archivo binario como texto Base64 para evitar corrupción de bytes
    private void enviarArchivoBase64(File f, DataOutputStream out) throws IOException {
        FileInputStream fis = new FileInputStream(f);
        byte[] buffer = new byte[3072]; // Múltiplo de 3 para Base64 limpio
        int bytesRead;
        while ((bytesRead = fis.read(buffer)) != -1) {
            byte[] chunk = new byte[bytesRead];
            System.arraycopy(buffer, 0, chunk, 0, bytesRead);
            String base64Line = Base64.getEncoder().encodeToString(chunk);
            out.writeUTF(base64Line);
        }
        fis.close();
        out.writeUTF("END");
    }

    // Obtiene frecuencias de caracteres para Huffman
    private Map<Character, Integer> getFrequencies(String path) throws IOException {
        BufferedReader file = new BufferedReader(new FileReader(path));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = file.readLine()) != null) {
            sb.append(line);
        }
        file.close();
        
        // El trim() es importante porque HuffmanCoding lo hace internamente
        String text = sb.toString().trim();

        Map<Character, Integer> frequency = new HashMap<>();
        for (char character : text.toCharArray()) {
            frequency.put(character, frequency.getOrDefault(character, 0) + 1);
        }
        return frequency;
    }

    // Reproduce archivos .wav usando Clip
    public void reproducirAudio(String ruta) {
        try {
            File audioFile = new File(ruta);
            if(ruta.toLowerCase().endsWith(".wav")) {
                System.out.println(">>> Reproduciendo audio original: " + audioFile.getName());
                AudioInputStream audioStream = AudioSystem.getAudioInputStream(audioFile);
                Clip clip = AudioSystem.getClip();
                clip.open(audioStream);
                clip.start();
                
                // Esperar a que termine la reproducción
                while(clip.getMicrosecondLength() != clip.getMicrosecondPosition()) {
                    Thread.sleep(100);
                }
                clip.close();
                System.out.println(">>> Fin de reproducción.");
            } else {
                System.out.println("(El archivo no es .wav, se omite reproducción automática)");
            }
        } catch (Exception e) {
            System.out.println("No se pudo reproducir audio: " + e.getMessage());
        }
    }
}