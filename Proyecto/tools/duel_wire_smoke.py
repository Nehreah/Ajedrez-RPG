"""Independent TCP wire-format smoke test. Requires Python + cryptography. Not an Android test."""
import socket, struct, os, hashlib
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
from cryptography.exceptions import InvalidTag

def read(sock, n):
    buf = bytearray()
    while len(buf) < n:
        chunk = sock.recv(n-len(buf))
        if not chunk:
            raise EOFError
        buf.extend(chunk)
    return bytes(buf)

def packet(key, direction, counter, message):
    data = key.encrypt(struct.pack('>IQ',direction,counter),message.encode(),None)
    return struct.pack('>I',len(data))+data

def receive(sock,key,direction,counter):
    n, = struct.unpack('>I',read(sock,4))
    if not 17 <= n <= 131072:
        raise ValueError('invalid size')
    return key.decrypt(struct.pack('>IQ',direction,counter),read(sock,n),None).decode()

with socket.socket() as server, socket.socket() as guest:
    server.bind(('127.0.0.1',0))
    server.listen(1)
    guest.connect(server.getsockname())
    host,_ = server.accept()
    with host:
        for s in (host,guest):
            s.settimeout(3)
            s.sendall(bytes.fromhex('41525001')+os.urandom(16))
        salt = read(guest,20)[4:]+read(host,20)[4:]
        def make(password):
            return AESGCM(hashlib.pbkdf2_hmac('sha256',password,salt,120000,32))
        a,b = make(b'123456789012'), make(b'123456789012')
        for index,move in enumerate(('f2f3','e7e5','g2g4','d8h4')):
            sender,receiver,k,l,d = (host,guest,a,b,1) if not index%2 else (guest,host,b,a,2)
            text = f'MOVE {index} {move}'
            frame = packet(k,d,index,text)
            sender.sendall(frame[:3])
            sender.sendall(frame[3:])
            assert receive(receiver,l,d,index)==text
            receiver.sendall(packet(l,3-d,index,f'ACK {index+1}'))
            assert receive(sender,k,3-d,index)==f'ACK {index+1}'
        for key,counter in [(make(b'123456789013'),3),(l,4)]:
            sender.sendall(frame)
            try: receive(receiver,key,d,counter)
            except InvalidTag: pass
            else: raise AssertionError('unexpected authentication')
        sender.sendall(struct.pack('>I',131073))
        try: receive(receiver,l,d,5)
        except ValueError: pass
        else: raise AssertionError('unexpected size')
print('OK: independent TCP model, fragmented frames, ACK, wrong code, replay, size bound')
