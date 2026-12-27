import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.PriorityQueue;

// in some parts of the code, i use stringBuilder instead of create object string with each manipulation(StringBuilder is mutable)
public class Compression {
    public byte[] compressFile(String file_path, int n) throws NoSuchAlgorithmException, IOException {
        MessageDigest compressSHA = MessageDigest.getInstance("SHA-256");
        long current = System.currentTimeMillis();
        HashMap<String, Integer> frequencies = new HashMap<>();
        // Size of chunk is nMB byte
        byte[] fileBytes = new byte[n * 1024 * 1024];
        int actualNumOfBytes;
        FileInputStream input_file = new FileInputStream(file_path);
        BufferedInputStream in_file = new BufferedInputStream(input_file, n * 1024 * 1024);
        while ((actualNumOfBytes = in_file.read(fileBytes)) != -1) {
            // System.out.println(actualNumOfBytes);
            getFrequencies(fileBytes, n, frequencies, actualNumOfBytes, compressSHA);
        }
        Node root = getHuffmanTree(frequencies);
        HashMap<String, String> code_words = new HashMap<>();
        StringBuilder code_word = new StringBuilder();
        if (root.getLeft() == null && root.getRight() == null) {
            code_word.append('0');
        }
        getCodeWords(code_words, root, code_word);
        long comressed_file_size = writeCompressedFile(code_words, file_path, n, input_file);
        System.out.println("Compression is done");
        File file = new File(file_path);
        System.out.println("Compression Ratio " + comressed_file_size * 1.0 / file.length());
        System.out.println("The Compression Time is " + (System.currentTimeMillis() - current) / 1000 + " sec "
                + (System.currentTimeMillis() - current) % 1000 + " ms");
        return compressSHA.digest();
    }

    private void getFrequencies(byte[] fileBytes, int n, HashMap<String, Integer> frequencies, int actualNumOfBytes,
            MessageDigest compressSHA) {
        for (int i = 0; i < actualNumOfBytes; i = i + n) {
            int x = n;
            if (i + n > actualNumOfBytes)
                x = actualNumOfBytes - i;
            byte[] store = Arrays.copyOfRange(fileBytes, i, i + x);
            String byteString = Arrays.toString(store);
            frequencies.compute(byteString, (key, val) -> val == null ? 1 : val + 1);
            compressSHA.update(store);
        }
        return;
    }

    private Node getHuffmanTree(HashMap<String, Integer> frequencies) {
        PriorityQueue<Node> huffman_tree = new PriorityQueue<>(new Comparator<Node>() {
            @Override
            public int compare(Node n1, Node n2) {
                return Integer.compare(n1.getFrequency(), n2.getFrequency());
            }
        });

        for (String byte_string : frequencies.keySet()) {
            Node node = new Node(byte_string, frequencies.get(byte_string), null, null);
            huffman_tree.add(node);
        }

        while (huffman_tree.size() > 1) {
            Node n1 = huffman_tree.poll();
            // System.out.println(n1.getByteString() + " " + n1.getFrequency());
            Node n2 = huffman_tree.poll();
            // System.out.println(n2.getByteString() + " " + n2.getFrequency());
            Node node = new Node(null, n1.getFrequency() + n2.getFrequency(), n1, n2);
            huffman_tree.add(node);
        }
        return huffman_tree.poll();
    }

    private void getCodeWords(HashMap<String, String> code_words, Node root, StringBuilder code_word) {
        int originalLen = code_word.length();
        if (root.getLeft() == null && root.getRight() == null) {
            code_words.put(root.getByteString(), code_word.toString());
            return;
        }
        getCodeWords(code_words, root.getLeft(), code_word.append('0'));
        code_word.setLength(originalLen);
        getCodeWords(code_words, root.getRight(), code_word.append('1'));
        code_word.setLength(originalLen);
        return;
    }

    private long writeCompressedFile(HashMap<String, String> code_words, String file_path, int n,
            FileInputStream input_file) throws IOException {

        File file = new File(file_path);
        String parent_path = file.getParent();
        String fileName = file.getName();
        String out_file_path;
        if (parent_path != null)
            out_file_path = parent_path + File.separator + "21011505." +
                    n + "." + fileName + ".hc";
        else
            out_file_path = "21011505." + n + "." + fileName + ".hc";

        FileOutputStream out_file = new FileOutputStream(out_file_path, true);
        DataOutputStream output_file = new DataOutputStream(out_file);

        writeHeader(code_words, output_file);

        byte[] fileBytes = new byte[n * 1024 * 1024];
        int actualNumOfBytes;
        StringBuilder stringOfBits = new StringBuilder();
        input_file = new FileInputStream(file_path);
        BufferedInputStream in_file = new BufferedInputStream(input_file, n * 1024 * 1024);
        BufferedOutputStream write_buffer = new BufferedOutputStream(output_file, n * 1024 * 1024);
        while ((actualNumOfBytes = in_file.read(fileBytes)) != -1) {
            String remBits = writeBinaryFile(code_words, n, write_buffer, fileBytes,
                    stringOfBits, actualNumOfBytes);
            stringOfBits = new StringBuilder();
            stringOfBits.append(remBits);
        }
        write_buffer.flush();
        byte[] file_bytes = new byte[1];
        int bit_int_word = 0;
        for (int i = 0; i < stringOfBits.length(); i++)
            bit_int_word = (bit_int_word << 1) | (stringOfBits.charAt(i) - '0');
        file_bytes[0] = (byte) (bit_int_word << (8 - stringOfBits.length()));
        output_file.write(file_bytes);
        output_file.writeInt(8 - stringOfBits.length());
        // System.out.println("Write file is completed");
        File file2 = new File(out_file_path);
        input_file.close();
        return file2.length();
    }

    private void writeHeader(HashMap<String, String> code_words, DataOutputStream out_file) throws IOException {
        out_file.writeInt(code_words.size());
        for (String code_word : code_words.keySet()) {
            String bit_strings = null;
            String[] byte_strings = code_word.replace("[", "").replace("]", "").split(", ");
            out_file.writeInt(byte_strings.length);
            for (int i = 0; i < byte_strings.length; i++) {
                out_file.write(Byte.parseByte(byte_strings[i]));
            }
            bit_strings = code_words.get(code_word);
            out_file.writeInt(bit_strings.length());
            byte[] bit_string = new byte[(bit_strings.length() + 7) / 8];
            // here instead of write int which is the value of code word in 4 bytes i try to
            // write the string in integer first then cast it to be byte so that reduce
            // storage
            int count = 0;
            int bit_int_word = 0;
            int bit_count = 0;
            for (int i = 0; i < bit_strings.length(); i++) {
                bit_int_word = (bit_int_word << 1) | (bit_strings.charAt(i) - '0');
                bit_count++;
                if (bit_count == 8) {
                    bit_string[count] = (byte) bit_int_word;
                    count++;
                    bit_int_word = 0;
                    bit_count = 0;
                }
            }
            if (bit_count > 0) {
                bit_string[bit_strings.length() / 8] = (byte) (bit_int_word << (8 - bit_count));
            }
            out_file.write(bit_string);
        }
        // System.out.println("Write header file is completed");
    }

    private String writeBinaryFile(HashMap<String, String> code_words, int n, BufferedOutputStream out_file,
            byte[] fileBytes,
            StringBuilder stringOfBits, int actualNumOfBytes) throws IOException {
        for (int i = 0; i < actualNumOfBytes; i = i + n) {
            int x = n;
            if (i + n > actualNumOfBytes)
                x = actualNumOfBytes - i;
            byte[] store = Arrays.copyOfRange(fileBytes, i, i + x);
            String byte_string = Arrays.toString(store);
            stringOfBits.append(code_words.get(byte_string));
        }
        // System.out.println(stringOfBits);
        int numOfBytes = stringOfBits.length() / 8;
        // System.out.println(numOfBytes);
        int numOfOverBits = stringOfBits.length() % 8;
        // System.out.println(numOfOverBits);
        String remBits = "";
        if (numOfOverBits != 0) {
            remBits = stringOfBits.substring(stringOfBits.length() - numOfOverBits);
            stringOfBits.setLength(stringOfBits.length() - numOfOverBits);
        }

        byte[] file_bytes = new byte[numOfBytes];
        int count = 0;
        int bit_int_word = 0;
        int bit_count = 0;

        for (int i = 0; i < stringOfBits.length(); i++) {
            bit_int_word = (bit_int_word << 1) | (stringOfBits.charAt(i) - '0');
            bit_count++;
            if (bit_count == 8) {
                file_bytes[count] = (byte) bit_int_word;
                count++;
                bit_int_word = 0;
                bit_count = 0;
            }
        }
        out_file.write(file_bytes);
        return remBits;
    }
}