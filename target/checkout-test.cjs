const {chromium}=require('./hero-tools/node_modules/playwright-core'),{spawn}=require('child_process');
const app=spawn('java',['@target/book.args','dk.ek.stylezone.StylezoneApplication','--server.address=127.0.0.1','--server.port=18453','--stylezone.stripe.key=','--stylezone.stripe.webhook=','--spring.datasource.url=jdbc:h2:mem:preview;MODE=MySQL','--spring.datasource.username=sa','--spring.datasource.password=','--spring.jpa.hibernate.ddl-auto=create-drop','--spring.sql.init.mode=never','--stylezone.admin-id=0','--stylezone.admin.password=temporary-browser-test'],{windowsHide:true});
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
await p.waitForURL('**/checkout');
const total=p.locator('.order-total strong');
assert.equal(await total.innerText(),'318 kr.');
await p.locator('.order-item:visible .quantities button').nth(1).click();
assert.equal(await total.innerText(),'487 kr.');
await p.locator('.order-item:visible .remove').last().click();
assert.equal(await total.innerText(),'338 kr.');
for(const width of [1440,390,320]){
await p.setViewportSize({width,height:840});
assert.equal(await p.evaluate(()=>document.documentElement.scrollWidth),width);
}
const response=p.waitForResponse('**/checkout/session');
await p.click('#buy');
console.log('unconfigured status',(await response).status());
await p.goto(url+'checkout?cancelled');
assert.equal(await total.innerText(),'338 kr.');
await p.locator('.order-item:visible .remove').click();
assert.ok(await p.isDisabled('#buy'));
console.log('Checkout tests passed');}finally{app.kill();if(browser)await browser.close()}
})();



