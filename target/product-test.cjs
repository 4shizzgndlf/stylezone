const {chromium}=require('./hero-tools/node_modules/playwright-core'),{spawn}=require('child_process');
const app=spawn('java',['@target/book.args','dk.ek.stylezone.StylezoneApplication','--server.address=127.0.0.1','--server.port=18453','--stylezone.stripe.key=','--spring.datasource.url=jdbc:h2:mem:preview;MODE=MySQL','--spring.datasource.username=sa','--spring.datasource.password=','--spring.jpa.hibernate.ddl-auto=create-drop','--spring.sql.init.mode=never','--stylezone.admin-id=0','--stylezone.admin.password=temporary-browser-test'],{windowsHide:true});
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
for(const [width,path] of [[1440,''],[390,'shop'],[320,'shop']]){
await p.setViewportSize({width,height:844});
await p.goto(url+path);
await p.locator('.product').first().click();
await p.waitForURL('**/shop/0');
assert.equal(await p.evaluate(()=>document.documentElement.scrollWidth),width);
assert.equal(await p.locator('.product-tile').count(),4);
await p.locator('.thumbnails button').last().click();
assert.ok(await p.locator('.gallery-main .packshot').evaluate(e=>getComputedStyle(e).backgroundImage.includes('lifestyle-0')));
await p.click('.gallery-main');
assert.ok(await p.isVisible('.gallery dialog'));
await p.keyboard.press('Escape');
await p.locator('.stepper button').last().click();
assert.equal(await p.innerText('#product-form output'),'338 kr.');
await p.click('#product-form button[type=submit]');
assert.equal(await p.innerText('.cart-dialog footer strong'),'338 kr.');
await p.click('.cart-row button');
await p.keyboard.press('Escape');
await p.locator('.product-tile .add-cart').first().focus();
await p.locator('.product-tile .add-cart').first().click();
assert.ok(p.url().endsWith('/shop/0'));
await p.evaluate(()=>sessionStorage.clear());
console.log(width,'OK');
}}finally{app.kill();if(browser)await browser.close()}
})();



