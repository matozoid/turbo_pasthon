# Standard input with the port, the hashes and curl's words, which differ per version, made
# the same in every run.
sed -E "s/127.0.0.1:[0-9]+/127.0.0.1:PORT/g
s/(curl: \([0-9]+\)) [^;]*;/\1 WHY;/g
s/$(sha256sum < www/greet.tar.gz | cut -c1-64)/TAR_HASH/g; s/$(sha256sum < www/greet.zip | cut -c1-64)/ZIP_HASH/g
s/$(sha256sum < www/other.zip | cut -c1-64)/OTHER_HASH/g"
