# qrcode-encode-decode
--Generate QR code in a simple way (Here used demo DTO using name,phone,mail) <br />
--Read info from QR code images <br />

**API Endpoint:** <br />
-GET > http://localhost:9090/qr/read-qr (param- fileName [string] ) <br />
-POST > http://localhost:9090/qr/generate-qr <br />
BODY: <br />
```
{
	"name" : "Trendy Apparel",
	"designation" : "Owner",
	"personalPhone" : "01671887770",
	"officePhone" : "01671887770",
	"mail" : "trendyapparel@gmail.com",
	"web" : "//www.facebook.com/share/1DTfLMFe1L/"
}
```
**Sample curl:** <br />
Generate QR:
```
curl -X POST http://localhost:9090/qr/generate-qr \
  -H "Content-Type: application/json" \
  -d '{
    "name" : "Trendy Apparel",
    "designation" : "Owner",
    "personalPhone" : "01671887770",
    "officePhone" : "01671887770",
    "mail" : "trendyapparel@gmail.com",
    "web" : "//www.facebook.com/share/1DTfLMFe1L/"
  }'
```
Response:
```
QRCode generated successfully, with png: Trendy Apparel_26_12_29_11_42_23_qr.png
```
Read QR:
```
curl -G "http://localhost:9090/qr/read-qr" \
  --data-urlencode "fileName=Trendy Apparel_26_12_29_11_42_23_qr.png"
```
**N.B:** <br />
-static filePath is used. <br />
-helper files added in res folder. <br />

