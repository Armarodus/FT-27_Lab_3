import sys
import os
import mmap
import socket

def run_recv_mode():
    line = sys.stdin.readline()
    if line:
        number = line.strip()
        # Повертаємо Java
        print(f"ПІДПРОЦЕС ОДЕРЖАВ: {number}, RESPONSE:ECHO:{number}", flush=True)

def run_mmap_mode():
    if os.path.exists("shared.dat"):
        with open("shared.dat", "r+") as f:
            with mmap.mmap(f.fileno(), 0) as mm:
                mm.seek(0)
                data = mm.readline().decode('utf-8').strip()
                if data:
                    mm.seek(0)
                    mm.write(f"PROCESSED:{data}\n".encode('utf-8'))
                    print(f"ПІДПРОЦЕС ЗЧИТАВ З RAM: {data}", flush=True)

def run_bcast_mode():
    client_socket = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    try:
        client_socket.connect(('127.0.0.1', 9999))
        data = client_socket.recv(1024).decode('utf-8').strip()
        if data:
            client_socket.sendall(f"ACK:{data}\n".encode('utf-8'))
            print(f"ПІДПРОЦЕС ЗЛОВИВ МЕРЕЖЕВИЙ ПАКЕТ: {data}", flush=True)
    except Exception as e:
        print(f"ПОМИЛКА МЕРЕЖI: {e}", flush=True)
    finally:
        client_socket.close()

if __name__ == "__main__":
    if len(sys.argv) > 1:
        mode = sys.argv[1]
        if mode == "recv":
            run_recv_mode()
        elif mode == "mmap":
            run_mmap_mode()
        elif mode == "bcast":
            run_bcast_mode()