const {chromium}=require('./hero-tools/node_modules/playwright-core'),{spawn}=require('child_process');
const app=spawn('java',['@target/book.args','dk.ek.stylezone.StylezoneApplication','--server.address=127.0.0.1','--server.port=18453','--spring.datasource.url=jdbc:h2:mem:preview;MODE=MySQL','--spring.datasource.username=sa','--spring.datasource.password=','--spring.jpa.hibernate.ddl-auto=create-drop','--spring.sql.init.mode=never','--stylezone.admin-id=0','--stylezone.admin.password=temporary-browser-test'],{windowsHide:true});
const url='http://127.0.0.1:18453/';
app.stderr.pipe(process.stderr);
app.stdout.on('data',d=>{console.log(d.toString().split('\n').filter(l=>l.includes('Caused by:')).join(''))});
(async()=>{
let browser;
try{
for(let i=0;i<60;i++){try{if((await fetch(url+'booking/times')).ok)break}catch{}await new Promise(r=>setTimeout(r,300))}
browser=await chromium.launch({channel:'chrome',headless:true});
const p=await browser.newPage();
p.setDefaultTimeout(5000);
await p.route('https://**',r=>r.abort());
const assert=require("node:assert/strict");
p.on("pageerror",err=>console.log(err.message));
await p.goto(url+"shop");
const visible=p.locator(".product-tile:visible strong");
assert.equal(await visible.count(),8);
for(const [sort,name] of [["high","Beard Oil"],["low","Sea Salt Spray"],["az","Beard Oil"],["za","Styling Cream"]]){
await p.selectOption(".shop-tools select",sort);
assert.equal(await visible.first().textContent(),name);
}
await p.click('button[value="Hårpleje"]');
assert.equal(await visible.count(),2);
await p.fill('.shop-search input','shampoo');
assert.equal(await visible.count(),1);
await p.reload();
assert.equal(await visible.count(),1);
await visible.first().click();
assert.equal(await p.innerText('dialog[open] h3'),'Shampoo');
await p.keyboard.press('Escape');
await p.fill('.shop-search input','xyz');
assert.equal(await visible.count(),0);
await p.click('#clear-filters');
await p.locator('.product').first().hover();
await p.locator('.add-cart').first().click();
await p.click('.nav-icon.cart-open');
console.log(await p.innerText('.cart-dialog'));
await p.keyboard.press('Escape');
for(const width of [1440,1024,390,320]){
await p.setViewportSize({width,height:850});
console.log(width,await p.evaluate(()=>document.documentElement.scrollWidth));
}
await p.goto(url);
console.log('slider',await p.locator('.product-track .product').count());
await p.click('.shop-link');
console.log(p.url());}finally{app.kill();if(browser)await browser.close()}
})();


