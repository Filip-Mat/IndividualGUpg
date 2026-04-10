import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.net.*;
import java.util.ArrayList;
import java.util.List;


public class Chat extends JFrame implements ActionListener {

    String joinPrefix = "JOIN:";
    String msgPrefix = "MSG:";
    String leavePrefix = "LEAVE:";

    String userName;
    String userMessage;
    String ip = "234.235.236.237";

    List<String> userList = new ArrayList<>();

    InetAddress iadr = InetAddress.getByName(ip);
    int port = 12540;
    MulticastSocket socket = new MulticastSocket();



    JPanel panel = new JPanel();
    JPanel readablePanels = new JPanel();
    JPanel messagePanel = new JPanel();
    JPanel exitPanel = new JPanel();

    JButton disconnectBtn = new JButton();

    JTextArea displayMessageList = new JTextArea();
    JTextArea displayUserList = new JTextArea();

    JTextField messageBox = new JTextField();

    public Chat() throws IOException{


        userName = JOptionPane.showInputDialog(null, "Ange Användarnamn");
        if (userName == null || userName.length() == 0) {
            System.exit(0);
        }

        this.setTitle(userName);
        this.add(panel);
        panel.setLayout(new BorderLayout());

        panel.add(exitPanel, BorderLayout.NORTH);
        panel.add(readablePanels, BorderLayout.CENTER);
        panel.add(messagePanel, BorderLayout.SOUTH);


        exitPanel.setPreferredSize(new Dimension(600, 80));
        messagePanel.setPreferredSize(new Dimension(600, 120));

        exitPanel.setLayout(new BorderLayout());
        exitPanel.add(disconnectBtn, BorderLayout.CENTER);
        disconnectBtn.setText("DISCONNECT");
        disconnectBtn.addActionListener(this);



        readablePanels.setLayout(new BorderLayout());
        displayMessageList.setEditable(false);
        displayUserList.setEditable(false);
        JScrollPane chatScroll = new JScrollPane(displayMessageList);
        JScrollPane userScroll = new JScrollPane(displayUserList);
        userScroll.setPreferredSize(new Dimension(150,0));
        readablePanels.add(chatScroll,BorderLayout.CENTER);
        readablePanels.add(userScroll,BorderLayout.EAST);

        messagePanel.setLayout(new BorderLayout());
        messagePanel.add(messageBox, BorderLayout.CENTER);
        messageBox.setFont(new Font("Arial", Font.PLAIN, 20));
        messageBox.addActionListener(this);



        this.setSize(600,600);
        this.setLocationRelativeTo(null);
        this.setVisible(true);
        setDefaultCloseOperation(EXIT_ON_CLOSE);



        Thread.startVirtualThread(() -> {
            try {
                MulticastSocket socket = new MulticastSocket(port);
                socket.setReuseAddress(true);
                InetSocketAddress group = new InetSocketAddress(iadr, port);

                socket.joinGroup(group, null);

                byte[] data = new byte[1024];
                DatagramPacket packet = new DatagramPacket(data, data.length);

                while (true) {
                    socket.receive(packet);
                    String message = new String(packet.getData(), 0, packet.getLength());

                    SwingUtilities.invokeLater(() ->{
                        if (message.startsWith(joinPrefix)){
                            String who = message.substring(joinPrefix.length());
                            userList.add(who);
                            displayMessageList.append(who + " joined the chat \n");
                            displayUserList.setText("");
                            for(String user : userList){
                                displayUserList.append(user + "\n");
                            }
                        }
                        else if (message.startsWith(msgPrefix)){
                            String msg = message.substring(msgPrefix.length());
                            displayMessageList.append(msg + "\n");
                        }
                        else if (message.startsWith(leavePrefix)){
                            String left = message.substring(leavePrefix.length());
                            userList.remove(left);
                            displayUserList.setText("");
                            for(String user : userList){
                                displayUserList.append(user + "\n");
                            }
                        }
                    });

                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        });
        try { Thread.sleep(100); } catch (InterruptedException ignored) {} //Makes it so you see yourself joining
        userJoined();

    }




    public static void main(String[] args){
        SwingUtilities.invokeLater(() -> {
            try {
                new Chat();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == messageBox) {
            sendMessage();
        }
        else if (e.getSource() == disconnectBtn){
            userLeave();
        }

    }


    private void sendMessage(){
        userMessage = messageBox.getText().trim();
        if (!userMessage.isEmpty()){
            String fullMessage = msgPrefix + userName + ": " + userMessage;
            byte[] data = fullMessage.getBytes();
            DatagramPacket packet = new DatagramPacket(data, data.length, iadr, port);
            try{
                socket.send(packet);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }

            messageBox.setText("");
        }

    }

    private void userJoined(){
        try {
            String joinMessage = joinPrefix + userName;

            byte[] data = joinMessage.getBytes();

            DatagramPacket packet = new DatagramPacket(data, data.length, iadr, port);

            socket.send(packet);

        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    private void userLeave(){
        try{
            String leaveMessage = leavePrefix + userName;

            byte[] data = leaveMessage.getBytes();

            DatagramPacket packet = new DatagramPacket(data, data.length, iadr, port);

            socket.send(packet);
        } catch (Exception e){
            e.printStackTrace();
        }

        System.exit(0);
    }
}
