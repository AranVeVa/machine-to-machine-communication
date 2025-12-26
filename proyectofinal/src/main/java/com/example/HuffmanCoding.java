package com.example;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Scanner;

public class HuffmanCoding {
    private String path;
    private PriorityQueue<HeapNode> heap;
    private Map<Character, String> codes;
    private Map<String, Character> reverse_mapping;

    // Constructor de HuffmanCoding
    public HuffmanCoding(String path) {
        this.path = path;
        this.heap = new PriorityQueue<>();
        this.codes = new HashMap<>();
        this.reverse_mapping = new HashMap<>();
    }

    // Clase interna HeapNode
    class HeapNode implements Comparable<HeapNode> {
        Character ch;
        int freq;
        HeapNode left;
        HeapNode right;

        HeapNode(Character ch, int freq) {
            this.ch = ch;
            this.freq = freq;
        }

        // Comparador para PriorityQueue (min-heap)
        @Override
        public int compareTo(HeapNode other) {
            return this.freq - other.freq;
        }
    }

    // Comprimir
    // Crear diccionario de frecuencias
    private Map<Character, Integer> make_frequency_dict(String text) {
        Map<Character, Integer> frequency = new HashMap<>();
        for (char character : text.toCharArray()) {
            frequency.put(character, frequency.getOrDefault(character, 0) + 1);
        }
        return frequency;
    }

    // Crear heap
    private void make_heap(Map<Character, Integer> frequency) {
        for (Map.Entry<Character, Integer> entry : frequency.entrySet()) {
            heap.add(new HeapNode(entry.getKey(), entry.getValue()));
        }
    }

    // Merge nodos
    private void merge_nodes() {
        while (heap.size() > 1) {
            HeapNode node1 = heap.poll();
            HeapNode node2 = heap.poll();

            HeapNode merged = new HeapNode(null, node1.freq + node2.freq);
            merged.left = node1;
            merged.right = node2;

            heap.add(merged);
        }
    }

    // Helper para generar códigos
    private void make_codes_helper(HeapNode root, String current_code) {
        if (root == null) return;

        if (root.ch != null) {
            codes.put(root.ch, current_code);
            reverse_mapping.put(current_code, root.ch);
            return;
        }

        make_codes_helper(root.left, current_code + "0");
        make_codes_helper(root.right, current_code + "1");
    }

    // Generar códigos a partir del árbol
    private void make_codes() {
        HeapNode root = heap.poll();
        make_codes_helper(root, "");
    }

    // Codificar texto con codes
    private String get_encoded_text(String text) {
        StringBuilder encoded_text = new StringBuilder();
        for (char character : text.toCharArray()) {
            encoded_text.append(codes.get(character));
        }
        return encoded_text.toString();
    }

    // Rellenar texto a múltiplos de 8
    private String pad_encoded_text(String encoded_text) {
        int extra_padding = 8 - (encoded_text.length() % 8);
        for (int i = 0; i < extra_padding; i++) {
            encoded_text += "0";
        }
        String padded_info = String.format("%8s", Integer.toBinaryString(extra_padding)).replace(' ', '0');
        return padded_info + encoded_text;
    }

    // Texto codificado en array de bytes
    private byte[] get_byte_array(String padded_encoded_text) {
        int len = padded_encoded_text.length();
        if (len % 8 != 0) {
            throw new RuntimeException("Encoded text not padded properly");
        }
        byte[] b = new byte[len / 8];
        for (int i = 0; i < len; i += 8) {
            String byte_str = padded_encoded_text.substring(i, i + 8);
            b[i / 8] = (byte) Integer.parseInt(byte_str, 2);
        }
        return b;
    }

    // Método principal de compresión
    public String compress() throws IOException {
        String filename = path.substring(0, path.lastIndexOf('.'));
        String output_path = filename + ".bin";

        BufferedReader file = new BufferedReader(new FileReader(path));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = file.readLine()) != null) {
            sb.append(line);
        }
        file.close();

        String text = sb.toString().trim();

        Map<Character, Integer> frequency = make_frequency_dict(text);
        make_heap(frequency);
        merge_nodes();
        make_codes();

        String encoded_text = get_encoded_text(text);
        String padded_encoded_text = pad_encoded_text(encoded_text);

        byte[] b = get_byte_array(padded_encoded_text);

        FileOutputStream output = new FileOutputStream(output_path);
        output.write(b);
        output.close();

        System.out.println("Compressed");
        return output_path;
    }

    // Descomprimir

    // Quitar padding
    private String remove_padding(String padded_encoded_text) {
        String padded_info = padded_encoded_text.substring(0, 8);
        int extra_padding = Integer.parseInt(padded_info, 2);

        padded_encoded_text = padded_encoded_text.substring(8);
        return padded_encoded_text.substring(0, padded_encoded_text.length() - extra_padding);
    }

    // Decodificar texto  con inverse codes
    private String decode_text(String encoded_text) {
        StringBuilder decoded_text = new StringBuilder();
        String current_code = "";

        for (char bit : encoded_text.toCharArray()) {
            current_code += bit;
            if (reverse_mapping.containsKey(current_code)) {
                decoded_text.append(reverse_mapping.get(current_code));
                current_code = "";
            }
        }
        return decoded_text.toString();
    }

    // Descompresión
    public String decompress(String input_path) throws IOException {
        String filename = path.substring(0, path.lastIndexOf('.'));
        String output_path = filename + "_decompressed.txt";

        FileInputStream file = new FileInputStream(input_path);
        StringBuilder bit_string = new StringBuilder();

        int b;
        while ((b = file.read()) != -1) {
            String bits = String.format("%8s", Integer.toBinaryString(b & 0xFF)).replace(' ', '0');
            bit_string.append(bits);
        }
        file.close();

        String encoded_text = remove_padding(bit_string.toString());
        String decompressed_text = decode_text(encoded_text);

        BufferedWriter output = new BufferedWriter(new FileWriter(output_path));
        output.write(decompressed_text);
        output.close();

        System.out.println("Decompressed");
        return output_path;
    }

    // Main
    public static void main(String[] args) throws IOException {
        Scanner sc = new Scanner(System.in);
        System.out.print("Cual archivo comprimo: ");
        String path = sc.nextLine();

        HuffmanCoding h = new HuffmanCoding(path);
        String output_path = h.compress();
        System.out.println("Compressed file path: " + output_path);

        String decom_path = h.decompress(output_path);
        System.out.println("Decompressed file path: " + decom_path);
    }
}

