const {chromium}=require('./hero-tools/node_modules/playwright-core'),{spawn}=require('child_process');
const app=spawn('java',['@target/book.args','dk.ek.stylezone.StylezoneApplication','--server.address=127.0.0.1','--server.port=18453','--stylezone.stripe.key=','--stylezone.stripe.webhook=','--spring.datasource.url=jdbc:h2:mem:preview;MODE=MySQL','--spring.datasource.username=sa','--spring.datasource.password=','--spring.jpa.hibernate.ddl-auto=none','--spring.sql.init.mode=always','--spring.sql.init.data-locations=file:./target/purchase.sql','--stylezone.admin-id=0','--stylezone.admin.password=temporary-browser-test'],{windowsHide:true});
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
const assert=require("node:assert/strict");p.on('pageerror',err=>console.log(err.message));
await p.goto(url+'shop');
for(const i of [0,1]){
await p.locator('.product').nth(i).hover();
await p.locator('.add-cart').nth(i).click();
}
await p.click('.nav-icon.cart-open');
await p.click('.cart-dialog footer a');
await p.waitForURL('**/login');
await p.fill('#username','Admin');
await p.fill('#password','temporary-browser-test');
await p.click('form button[type=submit]');
await p.waitForURL('**/checkout**');
assert.equal(await p.innerText('.order-total strong'),'318 kr.');
await p.goto(url+'checkout?session_id=cs_preview');
await p.waitForURL('**/account/orders/1');
console.log(await p.innerText('main'));
for(const width of [1440,390,320]){
await p.setViewportSize({width,height:840});
assert.equal(await p.evaluate(()=>document.documentElement.scrollWidth),width);
}
await p.click('main a.login-btn');
await p.waitForURL('**/account#purchases');
await p.click('.purchase-link');
await p.waitForURL('**/account/orders/1');
console.log('Account receipt verified');}finally{app.kill();if(browser)await browser.close()}
})();




