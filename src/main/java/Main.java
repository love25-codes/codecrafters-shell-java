import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        
        while(true){
            System.out.print("$ ");
            String command = sc.nextLine();
            if(command.equals("exit")){
                break;
            }
            if (command.startsWith("echo ")) {
               System.out.println(command.substring(5));
            }
            else if(command.startsWith("type ")) {
                String str = command.substring(5);
                if(str.equals("echo")){
                    System.out.println("echo is a shell builtin");
                }
                else if(str.equals("exit")){
                    System.out.println("exit is a shell builtin");
                }
                else if(str.equals("type")){
                    System.out.println("type is a shell builtin");
                }else{
                    System.out.println(str+": not found");
                }
            }
            else{
                System.out.println(command+": command not found");
            }
            
        }

        
    }
}
