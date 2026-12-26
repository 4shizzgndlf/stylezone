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
for(const width of [1440,390,320]){
await p.setViewportSize({width,height:844});
await p.goto(url+'shop');
if(width<900)await p.click('#hamburger');
await p.click('nav a[href$="#kontakt"]:visible');
await p.waitForURL('**/#kontakt');
await p.waitForTimeout(300);
console.log(width,await p.evaluate(()=>[document.documentElement.scrollWidth,document.querySelector('#kontakt').getBoundingClientRect().top,document.querySelector('#kontakt').previousElementSibling.id,document.querySelectorAll('nav a[href*="galleri"],nav a[href*="om-os"]').length]));
}}finally{app.kill();if(browser)await browser.close()}
})();



