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
const context=await browser.newContext();const p=await context.newPage();
p.setDefaultTimeout(5000);
await p.route('https://**',r=>r.abort());
p.on('response',r=>{if(r.request().isNavigationRequest())console.log(r.status(),r.url())});
for(const [path,selector,width] of [['account','.navbar-actions .logout-btn',1440],['','footer button[type=submit]',1440],['shop','.mobile-login .logout-btn',390]]){
await p.setViewportSize({width,height:840});
await p.goto(url+'login');
await p.fill('#username','Admin');
await p.fill('#password','temporary-browser-test');
await p.click('form button[type=submit]');
await p.waitForURL('**/account**');
if(path!=='account')await p.goto(url+path);
if(width===390)await p.click('#hamburger');

const other=await p.context().newPage();
await other.route('https://**',r=>r.abort());
await other.goto(url+'account');
await p.click(selector);
await p.waitForLoadState();
console.log((await p.innerText('body')).slice(0,100));
await p.goto(url+'account');
await other.locator('.logout-btn:visible').click();
await other.waitForLoadState();
console.log('old tab',other.url(),(await other.innerText('body')).slice(0,170));
await other.close();
}}finally{app.kill();if(browser)await browser.close()}
})();


