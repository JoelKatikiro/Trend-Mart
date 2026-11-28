const demoProducts = [
 {id:1,name:"Classic T-Shirt",category:"Clothing",price:499,image:"https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?auto=format&fit=crop&w=700&q=80",tag:"Everyday"},
 {id:2,name:"Urban Sneakers",category:"Shoes",price:1499,image:"https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=700&q=80",tag:"Popular"},
 {id:3,name:"Everyday Backpack",category:"Accessories",price:899,image:"https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=700&q=80",tag:"Everyday"},
 {id:4,name:"Minimal Wristwatch",category:"Accessories",price:1199,image:"https://images.unsplash.com/photo-1524805444758-089113d48a6d?auto=format&fit=crop&w=700&q=80",tag:"Classic"}
];
const $=id=>document.getElementById(id);
const money=n=>new Intl.NumberFormat("en-IN",{style:"currency",currency:"INR",maximumFractionDigits:0}).format(n);
let products=demoProducts, category="All", cart=readCart(), toastTimer;
function readCart(){try{return JSON.parse(localStorage.getItem("trendmart-cart")||"[]")}catch{return []}}
function saveCart(){localStorage.setItem("trendmart-cart",JSON.stringify(cart));renderCart()}
function notify(message){$("toast").textContent=message;$("toast").classList.add("show");clearTimeout(toastTimer);toastTimer=setTimeout(()=>$("toast").classList.remove("show"),2200)}
function renderProducts(){
 const term=$("search").value.trim().toLowerCase();
 const shown=products.filter(p=>(category==="All"||p.category===category)&&`${p.name} ${p.category} ${p.tag}`.toLowerCase().includes(term));
 $("result-count").textContent=`${shown.length} ${shown.length===1?"find":"finds"} to explore.`;
 const grid=$("product-grid");grid.replaceChildren();
 if(!shown.length){const empty=document.createElement("p");empty.className="empty-results";empty.textContent="No matches just yet. Try another search or category.";grid.append(empty);return}
 shown.forEach(p=>{
  const card=document.createElement("article");card.className="product-card";
  const visual=document.createElement("div");visual.className="product-image-wrap";
  const img=document.createElement("img");img.className="product-image";img.src=p.image;img.alt=p.name;img.loading="lazy";img.onerror=()=>{img.style.visibility="hidden"};
  const tag=document.createElement("span");tag.className="product-tag";tag.textContent=p.tag;
  const add=document.createElement("button");add.className="add-button";add.type="button";add.textContent="+";add.setAttribute("aria-label",`Add ${p.name} to bag`);add.onclick=()=>addToCart(p.id);
  visual.append(img,tag,add);
  const info=document.createElement("div");info.className="product-info";
  const top=document.createElement("div");top.className="product-info-top";
  const details=document.createElement("div");const name=document.createElement("h3");name.textContent=p.name;const cat=document.createElement("p");cat.className="product-category";cat.textContent=p.category;details.append(name,cat);
  const price=document.createElement("span");price.className="product-price";price.textContent=money(p.price);top.append(details,price);info.append(top);card.append(visual,info);grid.append(card);
 });
}
// The bag cannot hold more units than the database says are in stock (the server checks again at checkout).
function stockLimitMessage(p){return p.stock===0?`${p.name} is sold out`:`Only ${p.stock} of ${p.name} in stock`}
function addToCart(id){
 const p=products.find(x=>x.id===id);if(!p)return;
 const item=cart.find(x=>x.id===id);
 if(typeof p.stock==="number"&&(item?item.quantity:0)>=p.stock){notify(stockLimitMessage(p));return}
 if(item)item.quantity++;else cart.push({id,quantity:1});
 saveCart();notify(`${p.name} added to your bag`)
}
function renderCart(){
 const count=cart.reduce((s,x)=>s+x.quantity,0);$("cart-count").textContent=count;$("drawer-count").textContent=`(${count})`;
 const box=$("cart-items");box.replaceChildren();let subtotal=0;
 if(!cart.length){const p=document.createElement("p");p.className="cart-empty";p.textContent="Your bag is taking a little breather. Find something you love and add it here.";box.append(p)}
 cart.forEach(item=>{const p=products.find(x=>x.id===item.id);if(!p)return;subtotal+=p.price*item.quantity;
  const row=document.createElement("div");row.className="cart-item";const img=document.createElement("img");img.src=p.image;img.alt="";
  const details=document.createElement("div");const name=document.createElement("h3");name.textContent=p.name;const price=document.createElement("p");price.textContent=money(p.price);const qty=document.createElement("div");qty.className="qty-controls";
  const minus=document.createElement("button");minus.textContent="−";minus.setAttribute("aria-label","Decrease quantity");minus.onclick=()=>changeQty(item.id,-1);
  const number=document.createElement("span");number.textContent=item.quantity;const plus=document.createElement("button");plus.textContent="+";plus.setAttribute("aria-label","Increase quantity");plus.onclick=()=>changeQty(item.id,1);qty.append(minus,number,plus);details.append(name,price,qty);
  const remove=document.createElement("button");remove.className="remove-item";remove.textContent="Remove";remove.onclick=()=>{cart=cart.filter(x=>x.id!==item.id);saveCart()};row.append(img,details,remove);box.append(row);
 });
 $("cart-subtotal").textContent=money(subtotal);
}
function changeQty(id,delta){
 const item=cart.find(x=>x.id===id);if(!item)return;
 const p=products.find(x=>x.id===id);
 if(delta>0&&p&&typeof p.stock==="number"&&item.quantity>=p.stock){notify(stockLimitMessage(p));return}
 item.quantity+=delta;if(item.quantity<1)cart=cart.filter(x=>x.id!==id);saveCart()
}
function openCart(){$("cart").classList.add("open");$("cart").setAttribute("aria-hidden","false");$("cart-backdrop").hidden=false;$("cart-close").focus()}
function closeCart(){$("cart").classList.remove("open");$("cart").setAttribute("aria-hidden","true");$("cart-backdrop").hidden=true;$("cart-open").focus()}
document.querySelectorAll("[data-category]").forEach(btn=>btn.addEventListener("click",()=>{category=btn.dataset.category;document.querySelectorAll("[data-category]").forEach(b=>b.classList.toggle("active",b===btn));renderProducts()}));
$("search").addEventListener("input",renderProducts);$("cart-open").addEventListener("click",openCart);$("cart-close").addEventListener("click",closeCart);$("cart-backdrop").addEventListener("click",closeCart);document.addEventListener("keydown",e=>{if(e.key==="Escape"&&$("cart").classList.contains("open"))closeCart()});
$("checkout-button").addEventListener("click",checkout);
$("newsletter-form").addEventListener("submit",e=>{e.preventDefault();$("newsletter-message").textContent="Thanks! Newsletter signup is a demo and your address was not saved.";e.target.reset()});
$("menu-toggle")?.addEventListener("click",()=>{const expanded=$("menu-toggle").getAttribute("aria-expanded")==="true";$("menu-toggle").setAttribute("aria-expanded",String(!expanded));$("nav-links").classList.toggle("open",!expanded)});
document.querySelectorAll("#nav-links a").forEach(link=>link.addEventListener("click",()=>{$("nav-links").classList.remove("open");$("menu-toggle")?.setAttribute("aria-expanded","false")}));
async function loadProducts(){
 const status=$("load-status");
 try{
  const response=await fetch("api/products",{headers:{Accept:"application/json"}});
  if(!response.ok)throw new Error(`Product API returned HTTP ${response.status}`);
  const data=await response.json();
  if(!Array.isArray(data))throw new Error("Unexpected product API response");
  products=data.map(p=>({id:Number(p.id),name:String(p.name),category:p.category||"Other",price:Number(p.price),image:p.image||"",stock:Number(p.stock),tag:Number(p.stock)===0?"Sold out":Number(p.stock)<=5?"Low stock":"In stock"}));
  status.hidden=true;status.textContent="";
 }catch(error){
  // GitHub Pages is a static host; use sample products there only.
  if(location.hostname==="joelkatikiro.github.io"){
   products=demoProducts;status.hidden=false;status.textContent="Demo mode: showing sample products. The Java API and MySQL database run separately.";
  }else{
   products=[];status.hidden=false;status.textContent="Could not load products from the database. Check the Tomcat deployment and MySQL connection.";
   console.error("Trend Mart product loading failed:",error);
  }
 }
 renderProducts();renderCart();
}
/* ---- Backend integration: accounts and checkout -------------------------------------------- */
let currentUser=null;

// Every request carries X-Requested-With. The server rejects POST/PUT/DELETE without it, which blocks
// cross-site request forgery (a form on another website cannot add this header).
async function api(path,{method="GET",body}={}){
 const headers={Accept:"application/json","X-Requested-With":"fetch"};
 if(body)headers["Content-Type"]="application/json";
 const response=await fetch(path,{method,credentials:"same-origin",headers,body:body?JSON.stringify(body):undefined});
 const text=await response.text();
 let data=null;
 if(text){try{data=JSON.parse(text)}catch{data=null}}
 if(!response.ok)throw new Error((data&&data.error)||`Request failed (HTTP ${response.status})`);
 return data;
}
async function refreshUser(){
 try{currentUser=(await api("api/auth/me")).user}catch{currentUser=null}
 const button=$("auth-open");
 button.textContent=currentUser?`${currentUser.fullName.split(" ")[0]} · Sign out`:"Sign in";
 button.setAttribute("aria-label",currentUser?`Signed in as ${currentUser.label}. Sign out`:"Sign in or create an account");
}
function openAuth(message=""){
 $("auth-message").textContent=message;
 if($("cart").classList.contains("open"))closeCart();
 if(!$("auth-dialog").open)$("auth-dialog").showModal();
}
function closeAuth(){$("auth-dialog").close()}
function showAuthForm(which){
 $("login-form").hidden=which!=="login";$("register-form").hidden=which!=="register";
 $("auth-title").textContent=which==="login"?"Welcome back":"Create your account";$("auth-message").textContent="";
}
$("auth-open").addEventListener("click",async()=>{
 if(!currentUser){showAuthForm("login");openAuth();return}
 try{await api("api/auth/logout",{method:"POST"})}catch(error){console.error(error)}
 await refreshUser();notify("You have been signed out");
});
$("auth-close").addEventListener("click",closeAuth);
$("show-register").addEventListener("click",()=>showAuthForm("register"));
$("show-login").addEventListener("click",()=>showAuthForm("login"));
$("login-form").addEventListener("submit",async e=>{
 e.preventDefault();const form=new FormData(e.target);
 try{
  await api("api/auth/login",{method:"POST",body:{email:form.get("email"),password:form.get("password")}});
  e.target.reset();await refreshUser();closeAuth();notify("Welcome back!");
 }catch(error){$("auth-message").textContent=error.message}
});
$("register-form").addEventListener("submit",async e=>{
 e.preventDefault();const form=new FormData(e.target);
 try{
  await api("api/auth/register",{method:"POST",body:{fullName:form.get("fullName"),email:form.get("email"),password:form.get("password"),address:form.get("address")}});
  await api("api/auth/login",{method:"POST",body:{email:form.get("email"),password:form.get("password")}});
  e.target.reset();await refreshUser();closeAuth();notify("Account created — you are signed in");
 }catch(error){$("auth-message").textContent=error.message}
});

// Checkout sends only product ids and quantities. The server looks up the real prices, checks stock and
// saves the order and the stock reduction in one database transaction.
async function checkout(){
 const message=$("checkout-message"),button=$("checkout-button");
 if(!cart.length){message.textContent="Add an item to your bag before continuing.";return}
 if(!currentUser){message.textContent="Please sign in to place your order.";showAuthForm("login");openAuth("Sign in to place your order.");return}
 button.disabled=true;message.textContent="Placing your order…";
 try{
  const order=await api("api/orders",{method:"POST",body:{items:cart.map(x=>({productId:x.id,quantity:x.quantity}))}});
  cart=[];saveCart();
  message.textContent=`Order #${order.id} placed — total ${money(order.total)}. Payment is not connected yet, so it is saved as pending.`;
  await loadProducts(); // refresh the stock levels shown in the shop
 }catch(error){
  message.textContent=error.message;
  if(/sign in/i.test(error.message)){await refreshUser();showAuthForm("login");openAuth(error.message)}
 }finally{button.disabled=false}
}

$("year").textContent=new Date().getFullYear();loadProducts();refreshUser();
// GitHub Pages falls back to demo products because it cannot run Java Servlets or MySQL.
