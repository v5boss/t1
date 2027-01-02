# Ghép 4 trang trong thư mục này vào nguồn web trên Mac (TCX_MaNguon). Chỉ thay 4 mục trong worker.js, không đưa lên.
# Chạy: python3 -I dua_vao_mac.py <TCX_MaNguon> <thư mục chứa 4 trang>
import sys,os,re,base64,hashlib,shutil
R,S=sys.argv[1:3]; MOI={"/":("trang_chu.html","web/apps/trang_chu.html","645b847dd9e38bcd848cba62022ebabc38db52bc0f95fb78ff7c251af1e62e8d","/tcx2"),
"/remix":("remix.html","WEB APP/remiX.html","3eeb9b7107cf1ea1e43a338017223b66e367ec1d409fc63d181c2cbb0074f6a6",0),
"/video":("video.html","WEB APP/videoX.html","67c72a079f2d441602f674bfa1141b98810131a43ee6948ad64512dbe2834565",0),
"/camera":("camera.html","WEB APP/cameraX.html","2ba6a3e2f219c96bc263e34654e9f79bd5b0dd88a32ce9dc5b95fbb957447574",0)}
CU={"/":"a4ea0c0aa59558314a540f2dd32382cd3bd563d957aeb3defcb4a44a82c65336","/remix":"ce4fd45bafc3143a24211ba8188f2d083acdf89d66d5031b60031f5b1638b85a","/video":"6815d52827f5a5e78947f13affee939be2178115ff79e3b224f1b1a291c04685","/camera":"b88aa987d35ae5f76f848a5e4479dac92187e717590ff40bc06dd124cd0502a4"}   # bản đang chạy trên web lúc 17:13 ngày 02/01
rb=lambda p:open(p,"rb").read(); H=lambda b:hashlib.sha256(b).hexdigest()
W=os.path.join(R,"web/len_mang/worker.js"); w=rb(W).decode(); du={}
for k,(f,dich,sha,_) in MOI.items():
    b=rb(os.path.join(S,f)); assert H(b)==sha,("sai ban moi",f); du[k]=b
    m=re.findall('"%s":"([^"]*)"'%re.escape(k),w); assert len(m)==1,k
    assert H(base64.b64decode(m[0]))==CU[k],("worker.js khac web dang chay",k)
    if H(rb(os.path.join(R,dich)))!=CU[k]: sys.exit("DUNG: nguon tren Mac khac ban dang chay: "+dich)
B=os.path.join(R,".kho/truoc/truoc_dong_bo_github_02-01"); os.makedirs(B)
for p in ["web/len_mang/worker.js","README.md"]+[v[1] for v in MOI.values()]: shutil.copy2(os.path.join(R,p),B)
for k,(f,dich,_,_2) in MOI.items():
    w=re.sub('"%s":"[^"]*"'%re.escape(k),lambda _:'"%s":"%s"'%(k,base64.b64encode(du[k]).decode()),w); open(os.path.join(R,dich),"wb").write(du[k])
open(W,"w",encoding="utf-8",newline="").write(w); print("XONG",len(w.encode()),"byte",H(w.encode()))
