# Bản Cloudflare = bản GitHub (v5boss/hoangboss.com) + icon vàng (?v=3) + trang chủ tông xanh lá, có chat60 và Quản trị thay cho TCX
import sys,re,hashlib
G,O=sys.argv[1],sys.argv[2]
rd=lambda p:open(p,encoding='utf-8',newline='').read()
def wr(n,s):
    open(O+'/'+n,'w',encoding='utf-8',newline='').write(s); print(n,len(s.encode()),hashlib.sha256(s.encode()).hexdigest())
def t(s,a,b,k=1):
    assert s.count(a)==k,(a[:60],s.count(a)); return s.replace(a,b)
for n in('remix','video','camera'):
    s=rd(f'{G}/{n}.html'); s=t(s,f'{n}-180.png?v=4',f'{n}-180.png?v=3'); s=t(s,f'{n}-tab.png?v=4',f'{n}-tab.png?v=3'); wr(n+'.html',s)
h=rd(G+'/index.html')
h=t(h,'content="black"','content="black-translucent"'); h=t(h,'name="theme-color" content="#000000"','name="theme-color" content="#2E9E4F"'); h=t(h,'mauTc.content="#000000"','mauTc.content="#2E9E4F"')
for x in('180','tab','512'): h=t(h,f'href="boss-{x}.png"',f'href="/boss-{x}.png"')
h=t(h,'src="boss-512.png"','src="/boss-512.png"')
h=re.sub(r'/\* 31/12 · trang chủ đen trắng.*?\*/','/* 02/01 · bản Cloudflare: cách xếp và chức năng theo hoangboss.com, tông xanh lá, icon vàng */',h)
h=t(h,'background:#000;color:#fff;font:','background:#17673A;color:#fff;font:')
h=t(h,'/* một kiểu xếp','body{background:linear-gradient(#2E9E4F,#17673A) fixed}\n/* một kiểu xếp')
h=t(h,'color:#B4B4B4','color:rgba(255,255,255,.85)'); h=t(h,'border-top:1px solid #333','border-top:1px solid rgba(255,255,255,.25)'); h=t(h,'repeat(4,minmax(0,1fr));gap:2vw','repeat(3,minmax(0,1fr));gap:3vw 2vw'); h=t(h,' nav{gap:8px;',' nav{grid-template-columns:repeat(5,minmax(0,1fr));gap:8px;'); h=t(h,'text-decoration:none;font-size:','text-decoration:none;white-space:nowrap;font-size:')
h,n=re.subn(r'#nenKhung\{.*?/\* 13/12 V136 \*/\r?\n','',h); assert n==1
h=t(h,'<div id="nenKhung"></div>','')
h,n=re.subn(r'    <a class="the" data-nen="#F2F8F3" href="tcx\.html">.*?</a>\n','    <a class="the" target="_blank" rel="noopener" href="/chat60"><img src="/icon60-180.png" alt="">chat60</a>\n',h); assert n==1
for a in('remix','video','camera'): h=t(h,f'href="{a}.html"><img src="{a}-180.png?v=4"',f'href="/{a}"><img src="/{a}-180.png"')
h=t(h,'cameraX</a>\n','cameraX</a>\n    <a class="the" href="/quantri"><img src="/khien-180.png" alt="">Quản trị</a>\n')
a=h.index('  // 31/12 · GitHub cho máy nhớ'); b=h.index('  // 31/12 · bấm app nào')
h=h[:a]+'''  // 02/01 · tự lấy bản mới: trang còn mở trong máy mà quay lại thì so với bản trên mạng, khác thì tải lại (cách nhau ít nhất 1 phút)
  var banDau=null;
  function moiNhat(){ return fetch(location.href.split("#")[0],{cache:"no-store"}).then(function(r){ return r.ok?r.text():null; }).catch(function(){ return null; }); }
  function soBan(){ moiNhat().then(function(moi){ if(!moi) return; if(banDau===null){ banDau=moi; return; }
    var l=+sessionStorage.getItem("nhaTai")||0; if(moi!==banDau&&Date.now()-l>6e4){ sessionStorage.setItem("nhaTai",Date.now()); location.reload(); } }); }
  soBan(); document.addEventListener("visibilitychange",function(){ if(!document.hidden){ ve(); soBan(); } });
'''+h[b:]
a=h.index('  // 13/12 V136'); b=h.index('})();',a); h=h[:a]+h[b:]
wr('trang_chu.html',h)
