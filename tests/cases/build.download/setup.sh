# Makes the archives and a certificate, starts the server, and writes its address and the
# archives' hashes into the sources.
mkdir -p www/pkg/lib
cc -shared -fPIC -o www/pkg/lib/libgreet.so.1.0 greet.c
ln -s libgreet.so.1.0 www/pkg/lib/libgreet.so.1
(cd www && tar -czf greet.tar.gz pkg)
python3 - <<'END'
import zipfile
with zipfile.ZipFile("www/greet.zip", "w", zipfile.ZIP_DEFLATED) as z:
    z.write("greet.dll", "pkg/bin/greet.dll")
with zipfile.ZipFile("www/other.zip", "w", zipfile.ZIP_STORED) as z:
    z.writestr("greet.dll", "another file of that name")
END
openssl req -x509 -newkey rsa:2048 -nodes -subj /CN=test -addext subjectAltName=IP:127.0.0.1 \
    -days 2 -keyout key.pem -out cert.pem 2>/dev/null
: > requests
python3 serve.py > server.log 2>&1 &
echo $! > pid
until [ -f port ]; do sleep 0.05; done
sed -i "s/PORT/$(cat port)/; s/TAR_HASH/$(sha256sum < www/greet.tar.gz | cut -c1-64)/
s/ZIP_HASH/$(sha256sum < www/greet.zip | cut -c1-64)/; s/OTHER_HASH/$(sha256sum < www/other.zip | cut -c1-64)/" *.pst
