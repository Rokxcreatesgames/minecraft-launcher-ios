public final class HelloWorld {
    public static String message() {
        return "Java runtime started successfully!\n"
            + "Java version: " + System.getProperty("java.version") + "\n"
            + "VM: " + System.getProperty("java.vm.name");
    }

    public static void main(String[] args) {
        System.out.println(message());
    }
}