"""Serves the directory `www` over https on 127.0.0.1 for a minute, with the certificate
`cert.pem`. `port` gets the port, and `requests` a line for each request. `/plain` sends
the client to an http address."""
import functools
import http.server
import os
import ssl
import threading


class Handler(http.server.SimpleHTTPRequestHandler):
    def do_GET(self):
        with open("requests", "a") as log:
            print(self.path, file=log)
        if self.path == "/plain":
            self.send_response(302)
            self.send_header("Location", "http://127.0.0.1/greet.zip")
            self.end_headers()
        else:
            super().do_GET()

    def log_message(self, *args):
        pass


server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), functools.partial(Handler, directory="www"))
context = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
context.load_cert_chain("cert.pem", "key.pem")
server.socket = context.wrap_socket(server.socket, server_side=True)
threading.Timer(60, server.shutdown).start()
with open("port.part", "w") as f:
    f.write(str(server.server_port))
os.rename("port.part", "port")
server.serve_forever()
os._exit(0)
