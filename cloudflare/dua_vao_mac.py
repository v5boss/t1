# Ghép trang Cloudflare trong thư mục này vào nguồn web trên Mac (TCX_MaNguon). Chỉ thay đúng các trang nêu tên, không tự đưa lên.
# Chạy: python3 -I dua_vao_mac.py <TCX_MaNguon> <thư mục chứa trang mới> <tên thư mục sao lưu> <trang>=<sha256 đang chạy>:<sha256 mới> ...
import sys,os,re,base64,hashlib,shutil
R,S,LUU=sys.argv[1:4]
DICH={"trang_chu":("/","web/apps/trang_chu.html"),"remix":("/remix","WEB APP/remiX.html"),"video":("/video","WEB APP/videoX.html"),"camera":("/camera","WEB APP/cameraX.html")}
rb=lambda p:open(p,"rb").read(); H=lambda b:hashlib.sha256(b).hexdigest()
W=os.path.join(R,"web/len_mang/worker.js"); w=rb(W).decode(); viec=[]
for x in sys.argv[4:]:
    ten,v=x.split("="); cu,moi=v.split(":"); duong,dich=DICH[ten]; b=rb(os.path.join(S,ten+".html"))
    m=re.findall('"%s":"([^"]*)"'%re.escape(duong),w)
    if H(b)!=moi: sys.exit("DUNG: tai ve sai ban moi: "+ten)
    if len(m)!=1 or H(base64.b64decode(m[0]))!=cu: sys.exit("DUNG: worker.js khac web dang chay: "+ten)
    if H(rb(os.path.join(R,dich)))!=cu: sys.exit("DUNG: nguon tren Mac khac ban dang chay: "+dich)
    viec.append((duong,dich,b))
assert viec
B=os.path.join(R,".kho/truoc",LUU); os.makedirs(B)
for p in ["web/len_mang/worker.js","README.md"]+[v[1] for v in viec]: shutil.copy2(os.path.join(R,p),B)
for duong,dich,b in viec:
    w=re.sub('"%s":"[^"]*"'%re.escape(duong),lambda _:'"%s":"%s"'%(duong,base64.b64encode(b).decode()),w); open(os.path.join(R,dich),"wb").write(b)
open(W,"w",encoding="utf-8",newline="").write(w); print("XONG",len(w.encode()),"byte")
