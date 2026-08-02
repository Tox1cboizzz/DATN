import urllib.request, urllib.error, json
req = urllib.request.Request('http://localhost:8080/rest/products', 
  data=json.dumps({"name": "Quần âu mới tải lên", "image": "uploaded_media_1782365593240.png", "price": 500000.0, "available": True, "category": {"id": 1}}).encode('utf-8'), 
  headers={'Content-type': 'application/json'})
try:
    res = urllib.request.urlopen(req)
    print(res.read().decode('utf-8'))
except urllib.error.HTTPError as e:
    print('HTTPError:', e.code, e.reason)
    print(e.read().decode('utf-8'))
except Exception as e:
    print(e)
